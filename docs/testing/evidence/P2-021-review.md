# P2-021 verification

**Date:** 2026-12-04 (Asia/Colombo). **Reviewer:** executing agent; self-review, no independent approval.
**Base main:** `10ad378501a93a57ad0a03a7b92d597748823c8b`. P2-020 Done and PR #13 verified merged with original head `140c904ef8527aff797855b2ef1724034614e4de`. Synced main after clean-tree/tip checks; verified ancestry/content, worktrees, protection and no open source PR before deleting only feat/P2-020-request-validation locally/remotely. Intentional unmerged test/P1-043-ci-failure-probe preserved. New branch feat/P2-021-global-exception-handler.

## Scope and source review

Read AGENTS/README, task skill/workflow/DoD/template, roadmap/P2/exact row/dependency, architecture/SSDLC/security/Git rules, prior P2-020 learning, ADR0011/0016/0017 and exception/logging/CI guidelines. Official Spring 7.1 MVC error and ResponseEntityExceptionHandler/HttpHeaders/ProblemDetail APIs reviewed 2026-12-04; links in ADR0018. No new dependency/version/config or root reactor change. Windows checkout retained; Java/Maven/runtime run inside Ubuntu WSL.

Global advice creates safe fresh RFC9457 problems with stable codes and static details. It preserves framework status and independently copied headers, explicitly selects problem JSON and type about:blank. Unexpected controller Exception becomes 500 plus a fixed ERROR event with no throwable. No production fault endpoint, catch(Error), retry, business/Kafka state, auth/TLS, structured logging or task 22 implementation. Scope is MVC dispatch; filters/startup/committed/async/container fallback are not certified.

## Initial successful unit build and packaged contract failure

Executed formatter/app clean verify then packaged verifier in WSL. Formatting, compiler/style/convergence/package and all 19 application tests passed. The packaged verifier failed on 405 with `HTTP error failed its safe ProblemDetail contract`; fail-fast prevented subsequent root checks. A diagnostic rerun published only fixed check names: `ProblemDetail 405 failed checks: fields,type`. No raw response or exception dump was needed.

Official ProblemDetail API confirms type is unset by default, and absence semantically means about:blank. Corrected the implementation to explicitly set URI about:blank, retaining the intended five-field API instead of loosening the verifier. Added type assertion to the 500 test. This was a real schema/default-assumption failure, not a false claim that the initial end-to-end gate passed. HttpHeaders.copyOf was chosen from API study before the build; no header-mutation failure is invented.

## Final local commands and observed results

After the production correction, executed from repository root inside Ubuntu WSL:

```bash
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
bash scripts/wsl/lab.sh mvn clean verify
python3 scripts/ci/verify-test-reports.py
```

All exited0. Actual abbreviated output; raw startup/path/environment/exception metadata omitted:

```text
[INFO] BUILD SUCCESS
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 20.38 s -- in io.github.ru5iru.kafkalab.httpfailure.GlobalExceptionHandlerTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 6. 200 s -- in io.github.ru5iru.kafkalab.starter.ApplicationPropertiesTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 9.738 s -- in io.github.ru5iru.kafkalab.starter.EnvironmentProfilesTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.740 s -- in io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.017 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.101 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 10.60 s -- in io.github.ru5iru.kafkalab.starter.RequestValidationTest
[INFO] Tests run: 19, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: starter tests: 19 tests, zero failures/errors/skips
PASS: executable Boot 4.2.0 JAR, Java 25 bytecode, scoped runtime dependencies
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: IPv4-mapped IPv6 socket normalizes to the configured IPv4 loopback
PASS: base/local/ci/escaped override JSON over HTTP; loopback listeners; owned servers stopped
PASS: safe ProblemDetail schema/codes for 400/404/405/406/415; preserved headers; no request disclosure
PASS: validated preview boundaries; GET unchanged; synthetic rejected/malformed/path input absent from captured logs
PASS: malformed banner-mode rejected with nonzero exit and startup failure diagnostic
PASS: occupied loopback port rejected with nonzero exit and startup failure diagnostic
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.253 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.205 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeIT
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: surefire-reports: 1 tests, zero failures/errors/skips
PASS: failsafe-reports: 1 tests, zero failures/errors/skips
```

Application: seven suites / 19 tests (properties 3, profiles 6, existing HTTP 2, plain DI 2, wiring 2, validation 3, global failure 1). Tooling: one unit and one integration test, total 21; zero failures/errors/skips. Existing formatter Unsafe warning remains unsuppressed. No skip-test, timeout, checksum/TLS or gate weakening.

## Executed case matrix

| Check | Expected and actual | Result |
|---|---|---|
| DTO constraints | Missing/null/blank/oversize values -> 400 INVALID_REQUEST with exact static problem | Pass |
| Body conversion | Empty/null root/malformed/root array/object-valued field -> 400 INVALID_BODY | Pass |
| Unknown route | Synthetic path/query -> 404 NOT_FOUND, no instance/path/query disclosure | Pass |
| Wrong method | 405 METHOD_NOT_ALLOWED, Allow retains GET | Pass |
| Unsupported response | XML Accept -> 406 NOT_ACCEPTABLE and problem JSON | Pass |
| Unsupported input | text/plain -> 415 UNSUPPORTED_MEDIA_TYPE, Accept retains application/json | Pass |
| Exact wire shape | type/title/status/detail/code only; about:blank, standard title, expected status/static code/detail | Pass for packaged 400/404/405/406/415 |
| Invalid request logging | Rejected/malformed/path/query synthetic markers absent from each captured server log | Pass; scoped absence, not general DLP |
| Unexpected controller failure | Real test server throws synthetic exception/cause -> 500 INTERNAL_ERROR, no synthetic input/type/trace/instance | Pass |
| Terminal event | Existing managed Logback capture: exactly one ERROR HTTP_INTERNAL_ERROR, null throwable proxy | Pass |
| Recovery | GET healthy after 500; GET remains configured after invalid/valid preview | Pass |
| Positive regression | Five valid boundary/Unicode/escaped preview inputs per packaged server; base/local/ci/escaped config GET | Pass |
| Runtime ownership | Four port 0 servers; exact normalized loopback socket, HEAD behavior, remain alive, SIGTERM/reap only owned process | Pass |
| Startup failures | Invalid banner setting and occupied loopback port ->visible nonzero rejection | Pass |
| Packaging | Boot 4.2.0 executable JAR/Java 25; existing managed runtime/profile resources; no test fixture/JUnit | Pass |
| Root report guards | Nonempty tooling unit/integration suites, zero failures/errors/skips | Pass |

Packaged 500 is not injected; the real servlet fixture is supplied only to its test context, in a sibling package outside production component scanning. Its absence from the JAR is explicitly checked. The verifier runs the error/preview matrix across four packaged configurations. Captures use temporary bounded files and safe summaries, not committed raw logs. No forced cleanup was needed.

## Completion, tracking and publication gate

Completion gate parses seven actual Surefire suites/19 cases and both tooling reports; compares all packaged main resources byte-for-byte; checks new handler Java 25 bytecode and fixture exclusion; parses Python syntax. No POM/pin, resources, workflow, WSL launcher or tooling source changed. Mandatory 11 learning sections, ADR/current-doc links, exact 13-file task scope, whitespace/common-secret patterns and staged diff are checked before commit.

CSV integrity: 726 IDs in original order, 15 phases, 20 physical columns (18 named plus 2 inherited empty), UTF-8 without BOM, 727 CRLF records. Only P2-021 Status/Completed_Date/Notes/Evidence_Link change; P2-020 remains Done and P2-022 remains Not Started. Owner/effort stay unknown. No original roadmap phase edits. Hosted push/PR results and final commit/run/artifact identities are recorded in the PR after publication; not claimed here in advance.

The first temporary completion-check driver failed on Windows default text decoding after the runtime checks had passed. Corrected it to explicit UTF-8, repaired the note encoding, and reran the complete report/package/document/link/ledger gate successfully. No application source or test outcome changed; no failing gate was bypassed.

## Security, limitations and rollback

Only public synthetic data. No request/exception/cause in returned details or the new log event. MVC-observation/request internals and other framework loggers are not a general redaction guarantee. Existing resolver restriction remains defense in depth, trusted configuration may change levels/binding, and accepted text is intentionally echoed. No auth/TLS, rate/body-byte limits, secure diagnostic sink, async propagation or vulnerability scan. Repeated 500 events can flood logs and the fixed event lacks root-cause detail. WSL UID0, private-reporting limitation and formatter warning remain. P2-022 structured logging, P2-031 configuration validation, P2-032 SCA and later security/observability tasks retain ownership. No unresolved task-scoped blocking finding after the explicit type correction.

Rollback through ordinary reviewed task revert, assess clients/dependencies, then both builds/verifier. Earlier error defaults return and the 500 event disappears; preserve/reassess P2-020 resolver mitigation. No durable state/schema/cache migration or shared-history rewrite. [Learning](../../learning-notes/P2/P2-021.md), [ADR0018](../../architecture/decisions/0018-safe-global-http-errors.md).
