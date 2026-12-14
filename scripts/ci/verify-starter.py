#!/usr/bin/env python3
"""Check the packaged starter, test discovery and fail-fast startup without raw logs."""
import http.client
import ipaddress
import json
import os
import re
import socket
import tempfile
import time
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path
from zipfile import ZipFile


def verify():
    target = Path("applications/lab-starter/target")
    reports = list((target / "surefire-reports").glob("TEST-*.xml"))
    if not reports:
        raise ValueError("Starter test reports missing")
    total = 0
    for report in reports:
        suite = ET.parse(report).getroot()
        if suite.tag != "testsuite":
            raise ValueError("Unexpected starter report root")
        total += int(suite.attrib["tests"])
        if any(int(suite.attrib[key]) != 0 for key in ("failures", "errors", "skipped")):
            raise ValueError("Starter tests failed, errored or skipped")
    if total < 1:
        raise ValueError("No starter tests executed")
    print(f"PASS: starter tests: {total} tests, zero failures/errors/skips")

    artifact = target / "lab-starter-0.1.0-SNAPSHOT.jar"
    with ZipFile(artifact) as jar:
        manifest = jar.read("META-INF/MANIFEST.MF").decode("utf-8")
        if "Start-Class: io.github.ru5iru.kafkalab.starter.LabStarterApplication" not in manifest:
            raise ValueError("Wrong starter main class")
        if "Main-Class: org.springframework.boot.loader.launch.JarLauncher" not in manifest:
            raise ValueError("Missing Boot launcher")
        bytecode = jar.read("BOOT-INF/classes/io/github/ru5iru/kafkalab/starter/LabStarterApplication.class")
        if bytecode[:4] != b"\xca\xfe\xba\xbe" or int.from_bytes(bytecode[6:8], "big") != 69:
            raise ValueError("Starter must target Java 25")
        if any("/httpfailure/" in name for name in jar.namelist()):
            raise ValueError("Test-only fault controller leaked into packaged application")
        libraries = [name for name in jar.namelist() if name.startswith("BOOT-INF/lib/")]
        if "BOOT-INF/lib/spring-boot-4.2.0.jar" not in libraries:
            raise ValueError("Wrong Spring Boot runtime version")
        forbidden = ("junit", "surefire", "jetty", "spring-webflux", "spring-kafka", "kafka-clients", "postgresql", "spring-boot-actuator")
        if any(part in name for part in forbidden for name in libraries):
            raise ValueError("Unexpected test/reactive/Kafka/database/Actuator runtime dependency")
        for required in ("spring-boot-webmvc-4.2.0.jar", "spring-webmvc-7.1.0.jar",
                         "spring-boot-validation-4.2.0.jar", "hibernate-validator-9.1.6.Final.jar",
                         "jakarta.validation-api-3.1.1.jar"):
            if "BOOT-INF/lib/" + required not in libraries:
                raise ValueError("Required managed MVC runtime dependency missing")
        if not any("tomcat-embed-core-" in name for name in libraries):
            raise ValueError("Embedded Tomcat missing")
        for profile in ("local", "ci"):
            if f"BOOT-INF/classes/application-{profile}.properties" not in jar.namelist():
                raise ValueError("Packaged environment profile missing")
    print("PASS: executable Boot 4.2.0 JAR, Java 25 bytecode, scoped runtime dependencies")

    java = Path(os.environ["JAVA_HOME"]) / "bin/java"
    command = [str(java), "-jar", str(artifact)]
    cases = [
        ([], "Learn native Kafka clients before Spring Kafka."),
        (["--spring.profiles.active=local"], "Practice native Kafka client foundations in the local lab."),
        (["--spring.profiles.active=ci"], "Verify repeatable Kafka learning experiments in CI."),
        (["--lab.starter.learning-objective=Synthetic \"quoted\" text\nwith a newline"],
         'Synthetic "quoted" text\nwith a newline'),
    ]
    for arguments, objective in cases:
        verify_http_server(command, arguments, objective)
    print("PASS: base/local/ci/escaped override JSON over HTTP; loopback listeners; owned servers stopped")
    print("PASS: safe ProblemDetail schema/codes for 400/404/405/406/415; preserved headers; no request disclosure")
    print("PASS: validated preview boundaries; GET unchanged; synthetic rejected/malformed/path input absent from captured logs")

    failure = subprocess.run(command + ["--spring.main.banner-mode=invalid"],
                             capture_output=True, text=True, timeout=30)
    output = failure.stdout + failure.stderr
    if failure.returncode == 0 or "APPLICATION FAILED TO START" not in output or "invalid" not in output:
        raise ValueError("Malformed Boot option did not fail visibly")
    print("PASS: malformed banner-mode rejected with nonzero exit and startup failure diagnostic")

    with socket.socket() as occupied:
        occupied.bind(("127.0.0.1", 0))
        occupied.listen(1)
        port = occupied.getsockname()[1]
        collision = subprocess.run(command + [f"--server.port={port}"],
                                   capture_output=True, text=True, timeout=30)
        output = collision.stdout + collision.stderr
        if (collision.returncode == 0 or "APPLICATION FAILED TO START" not in output
                or "already in use" not in output):
            raise ValueError("Occupied loopback port did not cause a visible startup failure")
    print("PASS: occupied loopback port rejected with nonzero exit and startup failure diagnostic")


def request(port, method, path, accept="application/json", body=None, content_type=None):
    connection = http.client.HTTPConnection("127.0.0.1", port, timeout=5)
    try:
        headers = {"Accept": accept}
        if content_type is not None:
            headers["Content-Type"] = content_type
        connection.request(method, path, body=body, headers=headers)
        response = connection.getresponse()
        body = response.read(65537)
        if len(body) > 65536:
            raise ValueError("HTTP verification response exceeded its bound")
        return response.status, dict(response.getheaders()), body
    finally:
        connection.close()


def verify_http_server(command, arguments, objective):
    # File-backed capture avoids a full pipe deadlocking a persistent server; publish no raw logs.
    with tempfile.NamedTemporaryFile(mode="w+t", encoding="utf-8") as log:
        process = subprocess.Popen(command + ["--server.port=0", *arguments],
                                   stdout=log, stderr=subprocess.STDOUT, text=True)
        try:
            deadline = time.monotonic() + 30
            port = None
            while time.monotonic() < deadline:
                with open(log.name, encoding="utf-8") as reader:
                    output = reader.read(2 * 1024 * 1024 + 1)
                if len(output) > 2 * 1024 * 1024:
                    raise ValueError("Startup verification log exceeded its bound")
                match = re.search(r"Tomcat started on port (\d+)", output)
                if match and "Started LabStarterApplication" in output:
                    port = int(match.group(1))
                    break
                if process.poll() is not None:
                    raise ValueError("Packaged HTTP server exited before successful startup")
                time.sleep(0.1)
            if port is None:
                raise ValueError("Packaged HTTP server startup exceeded 30 seconds")
            listeners = subprocess.run(["ss", "-H", "-ltn", "sport", "=", f":{port}"],
                                       capture_output=True, text=True, timeout=5, check=True)
            addresses = [line.split()[3] for line in listeners.stdout.splitlines()]
            normalized = []
            for address in addresses:
                host, bound_port = address.rsplit(":", 1)
                ip = ipaddress.ip_address(host.strip("[]"))
                if isinstance(ip, ipaddress.IPv6Address) and ip.ipv4_mapped:
                    ip = ip.ipv4_mapped
                normalized.append((str(ip), int(bound_port)))
            if normalized != [("127.0.0.1", port)]:
                raise ValueError("Expected one loopback listener, never a wildcard")
            if any("::ffff:" in address for address in addresses):
                print("PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback")
            status, headers, body = request(port, "GET", "/api/learning-objective")
            if (status != 200 or headers.get("Content-Type", "").split(";")[0] != "application/json"
                    or json.loads(body) != {"objective": objective}):
                raise ValueError("HTTP objective representation did not match resolved configuration")
            status, _, body = request(port, "HEAD", "/api/learning-objective")
            if status != 200 or body != b"":
                raise ValueError("HEAD did not retain GET semantics without a body")
            response = request(port, "POST", "/api/learning-objective")
            verify_problem(response, 405, "METHOD_NOT_ALLOWED")
            if "GET" not in response[1].get("Allow", ""):
                raise ValueError("Unsupported method lost its Allow header")
            verify_problem(request(port, "GET", "/api/SyntheticPathP221?input=SyntheticQueryP221"),
                           404, "NOT_FOUND")
            verify_problem(request(port, "GET", "/api/learning-objective", "application/xml"),
                           406, "NOT_ACCEPTABLE")
            verify_preview(port, objective)
            with open(log.name, encoding="utf-8") as reader:
                captured = reader.read(2 * 1024 * 1024 + 1)
            if any(marker in captured for marker in ("RejectedSyntheticP220-", "SyntheticMalformedP221",
                                                       "SyntheticPathP221", "SyntheticQueryP221")):
                raise ValueError("Framework validation logging disclosed rejected request content")
            if process.poll() is not None:
                raise ValueError("HTTP server did not remain running after requests")
        finally:
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=15)
                except subprocess.TimeoutExpired:
                    process.kill()
                    process.wait(timeout=5)
                    raise ValueError("Owned HTTP server required forced cleanup") from None
            if process.returncode not in (0, 143, -15):
                raise ValueError("Owned HTTP server exited unexpectedly")


def verify_problem(response, expected_status, code):
    status, headers, body = response
    details = {
        "INVALID_REQUEST": "Request validation failed.",
        "INVALID_BODY": "The request could not be read.",
        "NOT_FOUND": "The requested resource was not found.",
        "METHOD_NOT_ALLOWED": "Use a supported HTTP method.",
        "NOT_ACCEPTABLE": "No supported response representation was requested.",
        "UNSUPPORTED_MEDIA_TYPE": "Use a supported request content type.",
    }
    error = json.loads(body)
    if (status != expected_status
            or headers.get("Content-Type", "").split(";")[0] != "application/problem+json"
            or set(error) != {"type", "title", "status", "detail", "code"}
            or error["type"] != "about:blank" or error["status"] != status
            or error["title"] != http.client.responses[status]
            or error["code"] != code or error["detail"] != details[code]):
        checks = {
            "status": status == expected_status,
            "media": headers.get("Content-Type", "").split(";")[0] == "application/problem+json",
            "fields": set(error) == {"type", "title", "status", "detail", "code"},
            "type": error.get("type") == "about:blank",
            "body_status": error.get("status") == status,
            "title": error.get("title") == http.client.responses[status],
            "code": error.get("code") == code,
            "detail": error.get("detail") == details[code],
        }
        raise ValueError(f"ProblemDetail {expected_status} failed checks: "
                         + ",".join(name for name, passed in checks.items() if not passed))


def verify_preview(port, configured_objective):
    path = "/api/learning-objective/preview"
    # Length limits apply to Java String UTF-16 units, not bytes or grapheme clusters.
    for value in ("x", "x" * 160, "  Synthetic public text  ", 'Synthetic "quotes"\nand newline', chr(0x1F600) * 80):
        payload = json.dumps({"objective": value}).encode("utf-8")
        status, headers, body = request(port, "POST", path, body=payload, content_type="application/json")
        if (status != 200 or headers.get("Content-Type", "").split(";")[0] != "application/json"
                or json.loads(body) != {"objective": value}):
            raise ValueError("Valid preview boundary did not round-trip as public JSON")
    invalid = [b"{}", b'{"objective":null}', b'{"objective":""}',
               json.dumps({"objective": " \t\n "}).encode(),
               json.dumps({"objective": "x" * 161}).encode(),
               json.dumps({"objective": chr(0x1F600) * 81}).encode(),
               json.dumps({"objective": "RejectedSyntheticP220-" + "x" * 160}).encode(),
               b"", b"null", b"{SyntheticMalformedP221", b"[]", b'{"objective":{}}']
    for index, payload in enumerate(invalid):
        response = request(port, "POST", path, body=payload, content_type="application/json")
        verify_problem(response, 400, "INVALID_REQUEST" if index < 7 else "INVALID_BODY")
    response = request(port, "POST", path, body=b"Synthetic public text", content_type="text/plain")
    verify_problem(response, 415, "UNSUPPORTED_MEDIA_TYPE")
    if "application/json" not in response[1].get("Accept", ""):
        raise ValueError("Unsupported content type lost its supported-media Accept header")
    verify_problem(request(port, "POST", path, accept="application/xml", body=b'{"objective":"x"}',
                           content_type="application/json"), 406, "NOT_ACCEPTABLE")
    status, _, body = request(port, "GET", "/api/learning-objective")
    if status != 200 or json.loads(body) != {"objective": configured_objective}:
        raise ValueError("Preview unexpectedly mutated configured learning state")



if __name__ == "__main__":
    verify()
