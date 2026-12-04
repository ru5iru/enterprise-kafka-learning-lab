# ADR-0018: Safe global MVC error responses

- **Status:** Accepted, 2026-12-04.
- **Related task:** P2-021 — Add global exception handler.
- **Decision makers:** Executing agent within the owner's authorized task workflow; self-review, no independent approval.
- **Scope:** HTTP learning starter; evolves the framework-default error behavior of ADR0016/0017. No dependency, profile or deployment change.

## Context

P2-020 introduced an untrusted JSON boundary and observed rejected values in a framework resolver warning. Its narrow logger mitigation remains in place. Clients now need predictable failure responses that preserve HTTP meaning without disclosing parser exceptions, invalid values, internal types or request paths. A global handler must not accidentally turn failures into success or strip protocol headers.

## Decision

Use one RestControllerAdvice extending Spring 7.1 ResponseEntityExceptionHandler. Override handleExceptionInternal to build a new RFC9457 ProblemDetail for each failure, with a static allowlisted detail and code. Keep the original status and independent HttpHeaders.copyOf(headers), then set application/problem+json. Calling the superclass preserves its committed-response and request-attribute behavior. The HttpHeaders(HttpHeaders) constructor writes through to its argument in this version and is not an independent-copy substitute.

For exercised cases the response has exactly type, title, status, detail and code. Type is explicitly set to URI about:blank; the factory leaves it unset by default, as the first packaged schema check demonstrated. Title is the standard HTTP reason. Validation produces INVALID_REQUEST; other current MVC 400 failures produce INVALID_BODY. Map 404/405/406/415 to NOT_FOUND/METHOD_NOT_ALLOWED/NOT_ACCEPTABLE/UNSUPPORTED_MEDIA_TYPE. Unspecified inherited statuses use HTTP_ERROR or INTERNAL_ERROR with a generic safe detail. No raw body/exception/cause/field errors, rejected value, path/query, instance or timestamp is copied. Spring 7.1 no longer automatically inserts request-path instance; wire checks enforce its absence. Clients must use status/code, not detail text. The generic 400 mapping is intentionally bounded to this starter's body-only inputs and needs review if query/path binding expands.

Unexpected controller Exceptions are translated once to 500/INTERNAL_ERROR. Emit only constant HTTP_INTERNAL_ERROR at ERROR through the already-managed logger, without exception/cause data. This is a terminal HTTP reporting boundary, not silent swallowing, catch(Error), a successful fallback or retry policy. It deliberately reduces root-cause visibility; structured logs, approved diagnostics/correlation, throttling and observability need their own tasks. No business exception hierarchy is invented.

Preserve 405 Allow and 415 supported-media Accept. Errors intentionally return problem JSON even for unsupported XML Accept. Do not enable a second Boot problem-details auto-advice or replace the MVC configuration. The existing resolver log-level setting remains defense in depth for other resolver paths. No new libraries or version overrides.

```mermaid
flowchart LR
  C[Local client] --> M[MVC mapping / body conversion / validation]
  M -->|valid| R[Learning controller]
  M -->|framework failure| A[Global advice]
  R -->|unexpected exception| A
  A -->|static event for unexpected 500| L[Managed logger]
  A -->|status + copied headers + safe problem JSON| C
```

## Alternatives and consequences

| Alternative | Assessment |
|---|---|
| Keep Boot defaults | Simple, but no stable application code and insufficient control over future detail disclosure. |
| Custom error DTO / controller-local handlers | Feasible, but duplicates standard problem semantics and handling across controllers. |
| Rewrite every built-in exception handler | Repeats framework status/header decisions; one protected hook keeps these semantics. |
| Return field errors or exception messages | More diagnostic detail, but can expose rejected input/internal implementation. |
| Catch all Throwable / return 200 fallback | Incorrect failure meaning and unsafe recovery from VM errors; rejected. |
| Log full exception/cause | Useful for diagnosis but may contain input/secrets; constant event is the reviewed minimal choice. |
| Production failure route | Adds unnecessary attack surface; use an isolated test-only controller instead. |

The error schema is an intentional change from an unversioned local lab default. There are no released external consumers or persistence migration. Successful GET/preview contracts remain. Advice is limited to MVC dispatch; filters, container error pages, startup, asynchronous/committed responses and Boot /error fallback are not certified. Input/rate/DoS limits, authentication, TLS, SCA and general log redaction remain separate controls. WSL loopback/UID0 and operator-override limitations remain.

## Verification and rollback

[Executed evidence](../../testing/evidence/P2-021-review.md) and [learning record](../../learning-notes/P2/P2-021.md) record actual results. Packaged tests check exact problem fields/codes, preserved headers, input-disclosure absence, four runtime selections, recovery and owned cleanup. A test-only controller outside the production scan root supplies 500; a captured managed Logback event checks no throwable metadata. The JAR verifier rejects leaked test fixtures.

Rollback is an ordinary reviewed task revert after checking later consumers, followed by both WSL clean builds and packaged verifier. It restores earlier framework error shapes and removes the safe 500 event; retain/reassess the P2-020 resolver mitigation. No reset, force-push, cache deletion or data migration.

## References

Reviewed 2026-12-04 against the selected Spring 7.1 API:

- [Spring MVC RFC9457 error responses](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html).
- [ResponseEntityExceptionHandler API](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/ResponseEntityExceptionHandler.html).
- [ProblemDetail API: unset type defaults semantically to about:blank](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/ProblemDetail.html).
- [HttpHeaders API: independent copy versus write-through constructor](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/HttpHeaders.html).
- [ADR0016](0016-loopback-learning-http-endpoint.md), [ADR0017](0017-validated-learning-preview.md), [WSL execution decision](0011-wsl-development-runtime.md).
