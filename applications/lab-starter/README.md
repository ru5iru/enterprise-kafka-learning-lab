# Spring Boot learning starter

P2-019 exposes the configured learning objective through Spring MVC and embedded Tomcat; P2-020 adds a stateless, validated preview request; P2-021 centralizes safe MVC error responses. This independently built application has no Kafka client, broker, database, Actuator, business service or container image. HTTP is unauthenticated and unencrypted; keep the default loopback binding. Profile names do not establish a security boundary.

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

`GET /api/learning-objective` returns 200 and `application/json`. The controller constructor receives `LearningGuide`; it returns a tiny response record containing only public objective text. Boot's Jackson converter handles JSON encoding. The typed configuration object and environment are never returned. The GET contract has no request body or configurable query input. Framework HTTP behavior includes HEAD without a body, unsupported POST returning 405 with Allow, an unknown path returning 404 and an unsupported Accept representation returning 406. Preview body validation is described below; safe MVC errors are described below; this does not implement an Order API or Kafka publication.

## Validated preview (P2-020)

`POST /api/learning-objective/preview` consumes JSON and returns 200/application/json with the accepted public text. It is a validation exercise: no stored resource is created, the configured GET value is never changed, and nothing is published to Kafka. With the application running, from a second WSL terminal:

```bash
curl --fail-with-body --silent --show-error \
  -H 'Content-Type: application/json' \
  --data '{"objective":"Practice a synthetic public objective"}' \
  http://127.0.0.1:8080/api/learning-objective/preview
```

```json
{"objective":"Practice a synthetic public objective"}
```

The nested request record combines `@NotBlank` (null/empty/whitespace rejection) with `@Size(max=160)` on objective; `@Valid @RequestBody` triggers the managed provider before the controller runs. Accepted surrounding whitespace is preserved. Length counts Java String UTF-16 units after deserialization, not UTF-8 bytes or user-perceived characters: 80 supplementary characters occupy 160 units. The limit belongs to preview input; it does not add a 160 limit to the separate configured GET property.

Missing/null/blank/over-limit objectives return 400. Empty/null-root/malformed/wrong-shape JSON returns 400; unsupported request Content-Type returns 415 and unsupported response Accept returns 406. MVC errors use the P2-021 ProblemDetail contract below. Input constraints are not a strict raw-JSON schema: mapper coercion/unknown-property defaults are unchanged and not certified. The 160 limit is a field rule, not a request-byte/rate/DoS limit. Only send public synthetic text: success intentionally echoes it, and loopback HTTP is unauthenticated/unencrypted.

A real test found that DefaultHandlerExceptionResolver WARN output included rejected values. Base properties now set only that class logger to ERROR. This removes its expected 4xx warnings while retaining error statuses and unrelated logging; it is not general redaction. Trusted overrides can undo the mitigation. Packaged checks verify one synthetic rejected marker is absent from client errors and captured logs; no broad DLP guarantee. P2-021 adds the safe error contract below; structured observations remain P2-022. See [ADR-0017](../../docs/architecture/decisions/0017-validated-learning-preview.md), [learning record](../../docs/learning-notes/P2/P2-020.md) and [executed evidence](../../docs/testing/evidence/P2-020-review.md).

## Safe HTTP errors (P2-021)

`GlobalHttpExceptionHandler` is a `RestControllerAdvice` extending Spring's `ResponseEntityExceptionHandler`. It preserves framework status codes and independently copies headers before selecting `application/problem+json`. Error JSON contains exactly `type`, `title`, `status`, `detail`, and `code`; the standard type is `about:blank`. It omits exception/cause text, rejected values, paths, query strings, instance, stack traces and timestamps. For example, a blank objective returns HTTP 400:

```json
{"type":"about:blank","title":"Bad Request","status":400,"detail":"Request validation failed.","code":"INVALID_REQUEST"}
```

| Failure | Status / code | Safe detail |
|---|---|---|
| DTO validation | 400 / INVALID_REQUEST | Request validation failed. |
| Unreadable body (other MVC 400 currently uses this mapping) | 400 / INVALID_BODY | The request could not be read. |
| Missing route/resource | 404 / NOT_FOUND | The requested resource was not found. |
| Unsupported method | 405 / METHOD_NOT_ALLOWED | Use a supported HTTP method. |
| Unsupported response representation | 406 / NOT_ACCEPTABLE | No supported response representation was requested. |
| Unsupported request content type | 415 / UNSUPPORTED_MEDIA_TYPE | Use a supported request content type. |
| Unexpected controller exception | 500 / INTERNAL_ERROR | The request could not be completed. |

405 retains `Allow`; 415 retains supported-media `Accept`. Errors intentionally use problem JSON even when the request asks for an unsupported XML representation. Clients should inspect status and code rather than parse exception text. Other inherited errors retain their status with a generic safe detail/code; those additional cases are not certified by this task. No localized or field-specific diagnostics are supplied.

The unexpected-exception boundary reports failure, emitting only `HTTP_INTERNAL_ERROR` at ERROR without a throwable or input. This trades detailed root-cause diagnostics for a small, safe initial contract. It is not structured logging, general redaction, correlation or a production diagnostic system. The existing resolver log-level mitigation remains defense in depth. Filter/container/startup errors, committed responses and asynchronous failures are outside this MVC guarantee; Boot's `/error` fallback is unchanged. There is no production failure endpoint: a test-only controller outside the application scan package exercises 500 and recovery and is excluded from the executable JAR. See [ADR-0018](../../docs/architecture/decisions/0018-safe-global-http-errors.md), [learning](../../docs/learning-notes/P2/P2-021.md), and [evidence](../../docs/testing/evidence/P2-021-review.md).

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

`clean verify` runs Enforcer, formatting, Checkstyle, Java 25 compilation, 19 JUnit tests and executable packaging. Two real-server tests exercise servlet startup/HTTP, and three request-validation tests cover boundaries, rejected bodies and stateless behavior; one isolated real-server failure test verifies safe 500 responses, a fixed error event and recovery; 13 binding/profile/DI tests retain their earlier behavior, with binding/profile contexts explicitly non-web. The CLI verifier runs after build: it checks reports, bytecode/runtime scope and both profile resources, then starts four owned JAR processes on OS-assigned ports. It verifies base/local/ci/escaped public override JSON, loopback listeners using `ss`, GET/HEAD/405/404/406, continued service and bounded SIGTERM cleanup. Each server checks the exact safe problem schema/codes, retained headers and synthetic path/malformed/rejected-value absence in captured logs, and exercises the validated preview matrix and verifies the configured GET is unchanged and a rejected synthetic marker is absent from captured logs/responses. It separately checks malformed banner-mode and occupied-port startup failures. Raw captured logs are discarded; fixed summaries and sanitized XML are published. This is HTTP/package verification, not a vulnerability or load test.

If port 8080 is occupied, stop only a process you own or choose a reviewed free port; never kill arbitrary Java processes. A `.jar.original` file lacks Boot's executable layout; run the repackaged JAR. Formatting can be corrected with `bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply`, followed by diff review and verification. The existing Spotless/JDK Unsafe warning remains. WSL currently defaults to UID0; no non-root runtime claim is made.

Rollback selection by removing all active-profile inputs and external overrides, then relaunch. Implementation rollback is an ordinary reviewed task revert and both clean builds plus verifier; no schema/state migration or shared-cache deletion. See [ADR-0016](../../docs/architecture/decisions/0016-loopback-learning-http-endpoint.md), [P2-019 learning](../../docs/learning-notes/P2/P2-019.md) and [evidence](../../docs/testing/evidence/P2-019-review.md). [Earlier lifecycle experiments](../../docs/development/application-lifecycle.md) remain dated non-web observations; web startup now holds the process open. Dedicated testing, observability, SCA and container lessons remain separate roadmap tasks.
