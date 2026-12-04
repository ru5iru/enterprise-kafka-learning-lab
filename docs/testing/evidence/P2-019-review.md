# P2-019 verification

**Date:** 2026-12-04 (Asia/Colombo). **Reviewer:** executing agent; self-review, no independent approval.
**Pre-task main:** `8abe5a77ac4e2f19ab070b98c8a67d576f87f768`. Dependency P2-018 Done. API verified PR #11 merged with original head `e6ad7d12ddc2d596378a2e07cd46bfda6d94ed8a`. Local main fast-forwarded; clean tree, exact tip/ancestry/content, worktree, no open source PR and remote protection checked before clearing only its merged branch locally/remotely. Intentional unmerged CI failure probe preserved.

## Scope, requirements and source review

Read AGENTS/README, task execution skill/workflow/template/DoD, roadmap/P2/exact task/dependency rows, architecture/SSDLC/security/Git instructions, dependency/configuration/exception policies, prior P2-018 note and relevant ADR0011/0015. Official Boot 4.2.0 servlet support/web-server context/property reference and Spring REST guide reviewed 2026-12-04; links in the learning note. ADR0016 records the intentional network/lifetime change. No original roadmap/phase rewrite.

Minimal resource: GET /api/learning-objective returns only public objective JSON through constructor-injected LearningGuide and a nested response record. Boot-managed MVC/Tomcat replaces direct base starter; shared defaults now bind 127.0.0.1. Same independent POM/parent/wrapper/toolchain; no root reactor, plugin, workflow, repository or WSL installation change. No Kafka/DB/business/Actuator/WebSocket endpoint, auth/TLS, request-body validation, custom exception handler or container. Other task statuses remain unchanged.

## Executed application build and dependency resolution

Inside Ubuntu WSL at repository root in the existing Windows checkout:

```bash
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml dependency:tree -Dscope=runtime -DoutputFile=target/runtime-dependencies.txt
```

All exited0 on the first build. Actual abbreviated output (no raw startup/stack/environment metadata):

```text
[INFO] BUILD SUCCESS
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 13.83 s -- in io.github.ru5iru.kafkalab.starter.ApplicationPropertiesTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.480 s -- in io.github.ru5iru.kafkalab.starter.EnvironmentProfilesTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 9.604 s -- in io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.008 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.086 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] BUILD SUCCESS
```

15 application tests in five suites: property3, profiles6, servlet/HTTP2, plain DI2, wiring negatives2. Zero failures/errors/skips. Existing Enforcer, formatter, Checkstyle, compiler lint-as-errors and executable repackage passed. The new servlet test asserts detected SERVLET type, active context, existing DI/default value, packaged bind address, real200 JSON media type and exact body. Another real-server context checks405/Allow,404,406 and recovery to 200. Configuration/profile-only tests explicitly use non-web mode; existing null/missing/ambiguous/blank/missing-config/profile negatives remain real.

Exact runtime tree observed (test dependencies excluded by scope):

```text
io.github.ru5iru.kafkalab:lab-starter:jar:0.1.0-SNAPSHOT
\- org.springframework.boot:spring-boot-starter-webmvc:jar:4.2.0:compile
   +- org.springframework.boot:spring-boot-starter:jar:4.2.0:compile
   |  +- org.springframework.boot:spring-boot-starter-logging:jar:4.2.0:compile
   |  |  +- ch.qos.logback:logback-classic:jar:1.6.6:compile
   |  |  |  +- ch.qos.logback:logback-core:jar:1.6.6:compile
   |  |  |  \- org.slf4j:slf4j-api:jar:2.0.20:compile
   |  |  +- org.apache.logging.log4j:log4j-to-slf4j:jar:2.26.1:compile
   |  |  |  \- org.apache.logging.log4j:log4j-api:jar:2.26.1:compile
   |  |  \- org.slf4j:jul-to-slf4j:jar:2.0.20:compile
   |  +- org.springframework.boot:spring-boot-autoconfigure:jar:4.2.0:compile
   |  +- jakarta.annotation:jakarta.annotation-api:jar:3.0.0:compile
   |  \- org.yaml:snakeyaml:jar:2.7:compile
   +- org.springframework.boot:spring-boot-starter-jackson:jar:4.2.0:compile
   |  \- org.springframework.boot:spring-boot-jackson:jar:4.2.0:compile
   |     \- tools.jackson.core:jackson-databind:jar:3.1.8:compile
   |        +- com.fasterxml.jackson.core:jackson-annotations:jar:2.21:compile
   |        \- tools.jackson.core:jackson-core:jar:3.1.8:compile
   +- org.springframework.boot:spring-boot-starter-tomcat:jar:4.2.0:compile
   |  +- org.springframework.boot:spring-boot-starter-tomcat-runtime:jar:4.2.0:compile
   |  |  +- org.springframework.boot:spring-boot-web-server:jar:4.2.0:compile
   |  |  +- org.apache.tomcat.embed:tomcat-embed-core:jar:11.0.27:compile
   |  |  +- org.apache.tomcat.embed:tomcat-embed-el:jar:11.0.27:compile
   |  |  \- org.apache.tomcat.embed:tomcat-embed-websocket:jar:11.0.27:compile
   |  \- org.springframework.boot:spring-boot-tomcat:jar:4.2.0:compile
   +- org.springframework.boot:spring-boot-http-converter:jar:4.2.0:compile
   |  +- org.springframework.boot:spring-boot:jar:4.2.0:compile
   |  |  +- org.springframework:spring-core:jar:7.1.0:compile
   |  |  |  \- commons-logging:commons-logging:jar:1.4.0:compile
   |  |  \- org.springframework:spring-context:jar:7.1.0:compile
   |  \- org.springframework:spring-web:jar:7.1.0:compile
   |     +- org.springframework:spring-beans:jar:7.1.0:compile
   |     \- io.micrometer:micrometer-observation:jar:1.18.0:compile
   |        \- io.micrometer:micrometer-commons:jar:1.18.0:compile
   \- org.springframework.boot:spring-boot-webmvc:jar:4.2.0:compile
      +- org.springframework.boot:spring-boot-servlet:jar:4.2.0:compile
      \- org.springframework:spring-webmvc:jar:7.1.0:compile
         +- org.springframework:spring-aop:jar:7.1.0:compile
         \- org.springframework:spring-expression:jar:7.1.0:compile
```

Existing JDK 25.0.5.1/Maven 3.10.2/Boot 4.2.0 retained. No transitive override; Tomcat 11.0.27 and Jackson core/databind 3.1.8/annotations 2.21 come from that BOM. Resolution/tests are not SCA or a security certification. Existing Spotless/JDK sun.misc.Unsafe warning remains unsuppressed.

## Packaged HTTP verifier: initial failure and correction

First `bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py` passed reports/JAR/runtime checks, then rejected the listener string with `ValueError: Expected one IPv4 loopback listener`. Its finally block terminated/reaped the owned process; the command pipeline stopped before root regression. No HTTP pass was fabricated for that attempt.

The JVM/Linux socket report used IPv4-mapped IPv6 notation for the configured IPv4 loopback. Replaced textual comparison with IP-address parsing and IPv4-mapped normalization, then still required exactly 127.0.0.1 and the assigned port. Did not allow wildcard/other addresses, change the server bind, weaken gates or increase timeouts. The corrected run observed and normalized mapped notation for all four positive servers below. Application Java/build output did not change.

## Successful packaged checks and tooling regression

Executed after correction:

```bash
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
bash scripts/wsl/lab.sh mvn clean verify
python3 scripts/ci/verify-test-reports.py
```

All exited0. Actual abbreviated output:

```text
PASS: starter tests: 15 tests, zero failures/errors/skips
PASS: executable Boot 4.2.0 JAR, Java 25 bytecode, scoped runtime dependencies
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: base/local/ci/escaped override JSON over HTTP; loopback listeners; owned servers stopped
PASS: malformed banner-mode rejected with nonzero exit and startup failure diagnostic
PASS: occupied loopback port rejected with nonzero exit and startup failure diagnostic
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.189 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.161 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeIT
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: surefire-reports: 1 tests, zero failures/errors/skips
PASS: failsafe-reports: 1 tests, zero failures/errors/skips
```

The complete reproducible verifier is committed at [scripts/ci/verify-starter.py](../../../scripts/ci/verify-starter.py); it is run by existing CI and needs the Linux JDK, Python standard library and ss (available here). No separate temporary source driver or hidden test dependency.

| Case executed against actual java -jar | Assertions / observed outcome |
|---|---|
| No profile | Original objective in one-field JSON; exact loopback listener |
| local | Local-profile objective returned over HTTP |
| ci | CI-profile objective returned over HTTP |
| Synthetic quoted/multiline objective override | JSON parsed back to the exact original public text; no string-built JSON |
| Each positive server | GET 200/media type/body; HEAD 200/no body; POST 405/Allow includes GET; missing path 404/no trace or exception fields; unsupported XML Accept 406; process stays alive |
| Each owned process | Startup bounded 30 seconds; HTTP operation 5 seconds; SIGTERM wait 15 seconds; stopped/reaped without forced cleanup; temporary captured logs discarded |
| Malformed banner mode | Nonzero exit plus startup failure diagnostic |
| Held loopback port | Second startup nonzero with already-in-use/failure diagnostic; holding socket closed |
| Tooling build/report guard | One unit plus one integration test, nonempty reports, zero failures/errors/skips |

Servers choose port 0 and report the port after actual binding. Socket inspection normalizes address notation and never accepts wildcard binding. HTTP client is direct loopback with bounded response reads and no proxy/redirect behavior. Each server's log file is temporary with separate reader handles, avoiding shared-offset polling races and full stdout-pipe deadlock. Only the owned child is terminated; kill fallback is bounded and reported as failure. No detached server or arbitrary Java cleanup. No in-flight request-draining claim.

## Artifact, documentation, ledger and security review

Post-build check parsed actual Surefire XML (five suites/15 cases), compared all three source resource byte sequences to executable-JAR entries, checked both controller/response Java 25 class versions and exact Tomcat JAR, and parsed verifier syntax. Dependency-tree pins checked. Root POM/plugins/wrapper/workflow/WSL/tooling sources remain unchanged. This complements actual wire tests, not a simulated implementation.

Final gate verifies all 11 learning sections/local links, ADR/current-state updates, exact 18-file scope, working/staged whitespace and common key/token/credential-URL patterns. Preserve 726 stable IDs/order/dependencies, 15 phases, 20 physical CSV columns (18 named plus 2 inherited empty), UTF-8 without BOM and 727 CRLF records. Only P2-019 Status/Completed_Date/Notes/Evidence_Link change. Owner/effort stay blank because unknown. No generated JAR/reports/logs/dependency-tree file is committed.

Security self-review: new local HTTP boundary, trusted operator sources and publicly returned text are explicit in ADR0016 and learning note. No secrets, real user data, wildcard default, broad CORS or new CI permission. Scoped404 response excludes trace/exception fields; general errors/diagnostics are not certified redaction. Bound address can be overridden; WSL/host forwarding and local callers remain concerns. Existing UID0/private-reporting limitation remains. No TLS/auth, SCA/SBOM or load claim. Broader controls remain owning tasks/phases; no task-scoped blocking finding after verifier correction.

## Completion, limits and rollback

Acceptance is demonstrated by a working packaged endpoint, positive/negative/failure checks and documented configuration/rollback. Executing-agent self-review is disclosed; no independent approval. Hosted results are recorded in the PR after publication, not invented here. No request-body validation/global handler/Actuator/metrics/business messaging, formal API versioning, production deployment, in-flight drain/load/vulnerability test or image work is claimed. P2-020 remains Not Started.

Ordinary reviewed task revert restores previous dependency/runtime/config/docs after downstream review, followed by both builds/verifier. No durable data/schema migration, cache deletion or history rewrite. [Learning record](../../learning-notes/P2/P2-019.md) and [ADR0016](../../architecture/decisions/0016-loopback-learning-http-endpoint.md) explain decisions and risks.
