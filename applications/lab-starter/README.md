# Spring Boot learning starter

P2-019 exposes one read-only learning resource through Spring MVC and embedded Tomcat. This independently built application has no Kafka client, broker, database, Actuator, business service or container image. HTTP is unauthenticated and unencrypted; keep the default loopback binding. Profile names do not establish a security boundary.

Keep editing the existing Windows checkout; run Java/Maven and the application inside Ubuntu WSL using the [pinned environment](../../docs/development/wsl-setup.md). From repository root in WSL:

```bash
# Requires the installed WSL JDK 25, unzip, sha256sum and validated HTTPS access to Central.
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
```

The last command stays running until stopped (Ctrl+C). From another WSL terminal:

```bash
curl --fail-with-body --silent --show-error http://127.0.0.1:8080/api/learning-objective
```

```json
{"objective":"Learn native Kafka clients before Spring Kafka."}
```

`GET /api/learning-objective` returns 200 and `application/json`. The controller constructor receives `LearningGuide`; it returns a tiny response record containing only public objective text. Boot's Jackson converter handles JSON encoding. The typed configuration object and environment are never returned. No request body or configurable query input is part of the contract. Framework HTTP behavior includes HEAD without a body, unsupported POST returning 405 with Allow, an unknown path returning 404 and an unsupported Accept representation returning 406. Custom request validation/error contracts remain P2-020/P2-021; this does not implement an Order API or Kafka publication.

## Runtime configuration

| Setting / selection | Default or effect |
|---|---|
| `server.address` | Packaged `127.0.0.1`; bind inside WSL. A trusted higher source can override it; no hard enforcement is claimed. |
| `server.port` | Boot default 8080; use `--server.port=0` for an OS-assigned test port. |
| `spring.application.name` | `kafka-lab-starter`; public framework metadata. |
| `lab.starter.learning-objective` | Public text returned by the endpoint; typed, required and non-blank. |
| No explicit profile | Original base objective; Spring default fallback, no default-specific file. |
| `local` | Practice native Kafka client foundations in the local lab. |
| `ci` | Verify repeatable Kafka learning experiments in CI. |

The same JAR supports explicit runtime selection; no Maven profile or CI marker selects it automatically:

```bash
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar --spring.profiles.active=local
bash scripts/wsl/lab.sh env SPRING_PROFILES_ACTIVE=ci java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
bash scripts/wsl/lab.sh java -Dspring.profiles.active=local -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
# Synthetic public override only; never put secrets here: this value is HTTP response data.
bash scripts/wsl/lab.sh env LAB_STARTER_LEARNINGOBJECTIVE='Synthetic public objective' java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
```

Among exercised sources, packaged defaults < external config data < environment < JVM system property < CLI. For conflicting files in the same packaged location, the last listed profile wins (`local,ci` versus `ci,local`). An external base can override packaged profile data. `spring.config.additional-location` augments defaults; `spring.config.location` replaces them and can remove required settings. Selection spelling is `SPRING_PROFILES_ACTIVE`; objective spelling is `LAB_STARTER_LEARNINGOBJECTIVE` (kebab dash removed). JVM `-D` goes before `-jar`; application `--` follows the JAR.

A valid unknown `locla` remains active and uses base data; there is no allowlist. Malformed `invalid/profile` fails, as does activation placed inside a profile-specific file. The existing record invariant rejects null/blank; full configuration validation remains P2-031. General diagnostics and record toString can expose values. This setting is public response content: never repurpose it for credentials, connection strings, internal configuration or sensitive learning notes. Default loopback reduces exposure; WSL forwarding/mirrored networking and launch overrides must still be reviewed. No CORS, authentication, TLS, public deployment or isolation guarantee is provided.

## Build, checks and troubleshooting

The root reactor builds only the tooling probe. `-f` selects this application independently; its parent resolves from the checkout without `mvn install`. Use the root-working-directory launcher for consistent settings/quality paths. The checksum-pinned Maven 3.10.2 wrapper uses the Linux user's `.m2/wrapper/dists` cache. Do not install Windows build dependencies or run `mvnw.cmd`. The wrapper trusts a populated cache; protect it and investigate checksum/TLS failures without disabling checks. No Docker or PostgreSQL server is needed.

`clean verify` runs Enforcer, formatting, Checkstyle, Java 25 compilation, 15 JUnit tests and executable packaging. Two real-server tests exercise servlet startup, JSON and HTTP rejections; 13 binding/profile/DI tests retain their earlier behavior, with binding/profile contexts explicitly non-web. The CLI verifier runs after build: it checks reports, bytecode/runtime scope and both profile resources, then starts four owned JAR processes on OS-assigned ports. It verifies base/local/ci/escaped public override JSON, loopback listeners using `ss`, GET/HEAD/405/404/406, continued service and bounded SIGTERM cleanup. It separately checks malformed banner-mode and occupied-port startup failures. Raw captured logs are discarded; fixed summaries and sanitized XML are published. This is HTTP/package verification, not a vulnerability or load test.

If port 8080 is occupied, stop only a process you own or choose a reviewed free port; never kill arbitrary Java processes. A `.jar.original` file lacks Boot's executable layout; run the repackaged JAR. Formatting can be corrected with `bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply`, followed by diff review and verification. The existing Spotless/JDK Unsafe warning remains. WSL currently defaults to UID0; no non-root runtime claim is made.

Rollback selection by removing all active-profile inputs and external overrides, then relaunch. Implementation rollback is an ordinary reviewed task revert and both clean builds plus verifier; no schema/state migration or shared-cache deletion. See [ADR-0016](../../docs/architecture/decisions/0016-loopback-learning-http-endpoint.md), [P2-019 learning](../../docs/learning-notes/P2/P2-019.md) and [evidence](../../docs/testing/evidence/P2-019-review.md). [Earlier lifecycle experiments](../../docs/development/application-lifecycle.md) remain dated non-web observations; web startup now holds the process open. Dedicated testing, observability, SCA and container lessons remain separate roadmap tasks.
