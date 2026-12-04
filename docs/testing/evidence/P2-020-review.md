# P2-020 verification

**Date:** 2026-12-04 (Asia/Colombo). **Reviewer:** executing agent; self-review, no independent approval.
**Pre-task main:** `7e16fcef2007a1994b5cb0103c4aef757e441d5a`. Dependency P2-019 Done. API verified PR #12 merged with original head `de490d6a7a016d4e848190b421fdd4693ee36a30`; fast-forwarded local main after clean-tree/exact-tip checks. Verified ancestry/content, worktrees, no open source PR and remote protection before clearing only its merged branch locally/remotely. Intentional unmerged CI failure probe preserved.

## Requirements, scope and SSDLC review

Read AGENTS/README, task skill/workflow/template/DoD, roadmap/P2/exact task/dependency row, architecture/SSDLC/security/Git instructions, dependency/configuration/exception/logging conventions, prior P2-019 note and ADR0011/0016. Official Spring 7.1/Boot4.2 validation/request-body/log-level and Jakarta 3.1 NotBlank/Size references reviewed 2026-12-04; links in the task note. ADR0017 records the added input boundary/provider/logging decision; no roadmap baseline rewrite.

The existing GET has no request DTO. Additive POST /api/learning-objective/preview consumes JSON, validates one public objective field (NotBlank and Size max 160), and echoes accepted text without changing config/state or publishing anything. Framework400/415/406 handling remains; no custom/global handler, structured log implementation, auth/TLS, Order model, persistence, Kafka, Actuator or image. Validation annotations are invoked through MVC Valid/RequestBody with a real provider, not assumed to validate direct Java record construction. Other tasks remain untouched.

## First successful build and diagnostic finding

Executed in Ubuntu WSL from repository root in the existing Windows checkout:

```bash
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml dependency:tree -Dscope=runtime -DoutputFile=target/runtime-dependencies.txt
```

All exited0:18 tests in six application suites, zero failures/errors/skips. A separate bounded log review observed the known synthetic rejected marker inside DefaultHandlerExceptionResolver's MethodArgumentNotValidException warning. Only synthetic public text was used. The observation is preserved as a boolean/category finding; raw rejected-value diagnostics are not committed. Client errors already omitted the marker. This was a real log-disclosure finding despite successful functional tests, not a fabricated failed test or exposure of credentials.

Correction: base properties set only logging.level.org.springframework.web.servlet.mvc.support.DefaultHandlerExceptionResolver=ERROR, following the existing sensitive-logging policy. No root logger shutdown, custom handler, status weakening or exception swallowing. Trade-off: fewer expected 4xx details until P2-021/P2-022 supply safe error codes/observations. A trusted higher source can undo the mitigation; no universal redaction claim.

## Rebuilt application and exact managed dependencies

Re-executed after the narrow logging change:

```bash
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml dependency:tree -Dscope=runtime -DoutputFile=target/runtime-dependencies.txt
```

Both exited0. Actual abbreviated output (raw startup/path/stack/environment metadata omitted):

```text
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 13.88 s -- in io.github.ru5iru.kafkalab.starter.ApplicationPropertiesTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 8.599 s -- in io.github.ru5iru.kafkalab.starter.EnvironmentProfilesTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.503 s -- in io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.006 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.081 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.230 s -- in io.github.ru5iru.kafkalab.starter.RequestValidationTest
[INFO] Tests run: 18, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] BUILD SUCCESS
```

Rebuilt log does not contain the rejected synthetic marker (asserted separately before packaged checks). App suites: properties3, profiles6, existing HTTP2, plain DI2, wiring negatives2 and request validation3 = 18 tests. Formatter/Checkstyle/compiler lint/Enforcer/repackage passed. Existing Spotless/JDK Unsafe warning remains unsuppressed. No skip-test/gate change.

Actual runtime dependency tree (test scope excluded):

```text
io.github.ru5iru.kafkalab:lab-starter:jar:0.1.0-SNAPSHOT
+- org.springframework.boot:spring-boot-starter-webmvc:jar:4.2.0:compile
|  +- org.springframework.boot:spring-boot-starter:jar:4.2.0:compile
|  |  +- org.springframework.boot:spring-boot-starter-logging:jar:4.2.0:compile
|  |  |  +- ch.qos.logback:logback-classic:jar:1.6.6:compile
|  |  |  |  +- ch.qos.logback:logback-core:jar:1.6.6:compile
|  |  |  |  \- org.slf4j:slf4j-api:jar:2.0.20:compile
|  |  |  +- org.apache.logging.log4j:log4j-to-slf4j:jar:2.26.1:compile
|  |  |  |  \- org.apache.logging.log4j:log4j-api:jar:2.26.1:compile
|  |  |  \- org.slf4j:jul-to-slf4j:jar:2.0.20:compile
|  |  +- org.springframework.boot:spring-boot-autoconfigure:jar:4.2.0:compile
|  |  +- jakarta.annotation:jakarta.annotation-api:jar:3.0.0:compile
|  |  \- org.yaml:snakeyaml:jar:2.7:compile
|  +- org.springframework.boot:spring-boot-starter-jackson:jar:4.2.0:compile
|  |  \- org.springframework.boot:spring-boot-jackson:jar:4.2.0:compile
|  |     \- tools.jackson.core:jackson-databind:jar:3.1.8:compile
|  |        +- com.fasterxml.jackson.core:jackson-annotations:jar:2.21:compile
|  |        \- tools.jackson.core:jackson-core:jar:3.1.8:compile
|  +- org.springframework.boot:spring-boot-starter-tomcat:jar:4.2.0:compile
|  |  +- org.springframework.boot:spring-boot-starter-tomcat-runtime:jar:4.2.0:compile
|  |  |  +- org.springframework.boot:spring-boot-web-server:jar:4.2.0:compile
|  |  |  +- org.apache.tomcat.embed:tomcat-embed-core:jar:11.0.27:compile
|  |  |  \- org.apache.tomcat.embed:tomcat-embed-websocket:jar:11.0.27:compile
|  |  \- org.springframework.boot:spring-boot-tomcat:jar:4.2.0:compile
|  +- org.springframework.boot:spring-boot-http-converter:jar:4.2.0:compile
|  |  +- org.springframework.boot:spring-boot:jar:4.2.0:compile
|  |  |  +- org.springframework:spring-core:jar:7.1.0:compile
|  |  |  |  \- commons-logging:commons-logging:jar:1.4.0:compile
|  |  |  \- org.springframework:spring-context:jar:7.1.0:compile
|  |  \- org.springframework:spring-web:jar:7.1.0:compile
|  |     +- org.springframework:spring-beans:jar:7.1.0:compile
|  |     \- io.micrometer:micrometer-observation:jar:1.18.0:compile
|  |        \- io.micrometer:micrometer-commons:jar:1.18.0:compile
|  \- org.springframework.boot:spring-boot-webmvc:jar:4.2.0:compile
|     +- org.springframework.boot:spring-boot-servlet:jar:4.2.0:compile
|     \- org.springframework:spring-webmvc:jar:7.1.0:compile
|        +- org.springframework:spring-aop:jar:7.1.0:compile
|        \- org.springframework:spring-expression:jar:7.1.0:compile
\- org.springframework.boot:spring-boot-starter-validation:jar:4.2.0:compile
   \- org.springframework.boot:spring-boot-validation:jar:4.2.0:compile
      +- org.apache.tomcat.embed:tomcat-embed-el:jar:11.0.27:compile
      \- org.hibernate.validator:hibernate-validator:jar:9.1.6.Final:compile
         +- jakarta.validation:jakarta.validation-api:jar:3.1.1:compile
         +- org.jboss.logging:jboss-logging:jar:3.6.3.Final:compile
         \- com.fasterxml:classmate:jar:1.8.0:compile
```

New managed provider/API versions are recorded in ADR0017; existing Java 25.0.5.1/Maven 3.10.2/Boot 4.2.0/tool/plugin pins remain. No transitive override, new repository, Windows installation or new root reactor member. Resolution and tests are not SCA/SBOM or CVE-free certification.

## Successful packaged verification and root regression

Executed after the rebuilt app:

```bash
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
bash scripts/wsl/lab.sh mvn clean verify
python3 scripts/ci/verify-test-reports.py
```

All exited0. Actual abbreviated output:

```text
PASS: starter tests: 18 tests, zero failures/errors/skips
PASS: executable Boot 4.2.0 JAR, Java 25 bytecode, scoped runtime dependencies
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: base/local/ci/escaped override JSON over HTTP; loopback listeners; owned servers stopped
PASS: validated preview boundaries/invalid bodies/media types; GET unchanged; rejected input absent from captured logs
PASS: malformed banner-mode rejected with nonzero exit and startup failure diagnostic
PASS: occupied loopback port rejected with nonzero exit and startup failure diagnostic
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.224 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.132 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeIT
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: surefire-reports: 1 tests, zero failures/errors/skips
PASS: failsafe-reports: 1 tests, zero failures/errors/skips
```

The complete portable verifier is committed at [scripts/ci/verify-starter.py](../../../scripts/ci/verify-starter.py); existing CI executes it after building the app. It uses Linux Java/Python/ss, direct loopback requests, bounded response reads, temporary captured logs and owned subprocess cleanup. No hidden temporary driver or raw environment dump.

| Executed case | Expected and actual outcome |
|---|---|
| Valid bound text | 1 and 160 ASCII units, preserved padded text, quoted/newline text and 80 supplementary characters round-trip 200 JSON |
| Invalid field values | Missing/null/empty/whitespace,161 ASCII units,81 supplementary characters and overlong synthetic marker -> 400 |
| Unreadable body | Empty, null root, malformed JSON, root array and object-valued field -> 400 |
| Media contracts | text/plain input 415; XML Accept 406 |
| Statelessness | GET after preview still equals each server's configured value |
| Disclosure check | Tested invalid error JSON omits marker and message/errors/trace/exception keys; captured server logs omit the marker |
| Profile/config regression | Repeat matrix on base/local/ci/escaped public config override; no settings mutation |
| Existing HTTP/process checks | Original GET/HEAD,405/Allow,404,406, actual normalized loopback listener, continued service, owned SIGTERM/reap pass |
| Startup failure checks | Invalid banner-mode and held loopback port reject nonzero with visible diagnostics |
| Tooling regression | One unit plus one integration test, zero failures/errors/skips, report guards pass |

Five positive and twelve invalid preview bodies plus415/406/unchanged GET run on each of four positive packaged servers. Length observations reflect UTF-16 units after conversion, not request bytes/graphemes. No general scalar-coercion/unknown-field/strict-JSON-schema policy was implemented or certified. Error response/log absence assertions are scoped, not a DLP claim. Provider/API JAR pins, profile resources and Java 25 bytecode are checked. Context/process cleanup retains prior bounds; no timeouts/TLS/checksum gates were relaxed and no forced cleanup was needed.

## Post-build document, artifact and tracking checks

Completion gate parses actual six Surefire XML suites/18 cases and compares every main resource byte-for-byte with its executable-JAR entry. It checks the request record's Java 25 class header, validation provider/API libraries, dependency-tree pins and verifier Python syntax. Root POM/wrapper/workflow/WSL/tooling sources remain unchanged. No generated JAR, report, raw log or dependency tree is committed.

All 11 learning sections, new ADR/current-doc links and exact 16-file scope are checked. Preserve 726 task IDs/order/dependencies, 15 phases, 20 physical CSV columns (18 named plus 2 inherited empty), UTF-8 without BOM and 727 CRLF records. Only P2-020 Status/Completed_Date/Notes/Evidence_Link change; unknown owner/effort remain blank. Working/staged whitespace and common key/token/credential-URL patterns checked before commit. Hosted results are recorded in the PR after publication, not invented here.

## Security limits and rollback

Only public synthetic text; accepted text is intentionally returned. Validation does not authenticate, sanitize HTML, limit raw request bytes/rate/concurrency, isolate host/WSL networks or redact all diagnostics. Parsing precedes field validation; trusted overrides can alter loopback/log defaults. Existing WSL UID0/private-reporting limitation and formatter warning remain. No task-scoped blocker after logging correction. Global errors/structured logs P2-021/P2-022, typed config P2-031, SCA P2-032 and security phases retain scope; P2-021 remains Not Started.

Ordinary reviewed task revert removes preview/provider/narrow policy and corresponding checks/docs after downstream review, followed by both builds/verifier. No state/schema/cache migration or shared-history rewrite. Reverting the log policy restores the observed risk and needs reassessment before accepting input again. [Learning record](../../learning-notes/P2/P2-020.md), [ADR0017](../../architecture/decisions/0017-validated-learning-preview.md).
