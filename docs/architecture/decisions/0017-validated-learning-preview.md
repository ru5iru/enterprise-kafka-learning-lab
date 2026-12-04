# ADR-0017: Validate a stateless learning-objective preview request

- **Status:** Accepted, 2026-12-04.
- **Related task:** P2-020 — Validate REST requests.
- **Decision makers:** Executing agent under the owner's task workflow.
- **Scope:** Additive input contract on the local starter; ADR-0016's loopback, build and runtime choices remain applicable.

## Context

The existing GET resource has no application input to validate. P2-020 needs a real request-body exercise without introducing an Order domain, persistence, Kafka publication or the next task's global error handler. Input is untrusted and may appear in framework diagnostics even when no application logger prints it.

## Decision

Add `POST /api/learning-objective/preview`, consuming and producing application/json. Its nested immutable request record has one objective field annotated with Jakarta `@NotBlank` and `@Size(max=160)`. The controller argument uses `@Valid @RequestBody`. Deserialization and validation occur before handler execution; the handler returns the existing one-field response record with exactly the accepted bound text. Do not trim, normalize, persist, replace configured metadata or publish a message. Successful previews return 200; this is computation, not creation of a stored resource.

The new small input route is necessary because the existing GET deliberately has no request DTO. Keep GET and its method restrictions unchanged. Request/response records here describe transport data, not a premature domain/DTO architecture. Direct Java construction of the request record does not invoke MVC validation. The bound String constraints do not constitute a strict raw-JSON schema; mapper coercion/unknown-field defaults are not changed or certified by this decision.

Add `spring-boot-starter-validation` under the existing Boot 4.2.0 BOM. Actual WSL resolution provides Hibernate Validator 9.1.6.Final, Jakarta Validation API 3.1.1, JBoss Logging 3.6.3.Final and ClassMate 1.8.0; existing Tomcat EL 11.0.27 supplies expression-language support. Keep all established tool/framework/plugin pins, no individual provider overrides or new repositories. Starter presence supplies an implementation, while annotations alone would not. No class-level `@Validated`/method proxy is needed for this MVC argument validation path.

The 160 limit is an intentionally small public learning-field contract, not a production body-size/DoS budget or business requirement. It measures Java String UTF-16 units after deserialization, including surrounding whitespace, not bytes/grapheme clusters. `@NotBlank` supplies null/empty/whitespace rejection that `@Size` alone does not. Tests exercise ASCII1/160/161 and packaged checks also exercise80/81 supplementary Unicode characters (160/162 UTF-16 units).

Initial real-HTTP tests passed but a synthetic rejected marker appeared in DefaultHandlerExceptionResolver's validation WARN. Set only `logging.level.org.springframework.web.servlet.mvc.support.DefaultHandlerExceptionResolver=ERROR` in base properties to suppress that resolver's value-bearing warning. Keep request statuses/rejection unchanged. Do not suppress root/web logging, invent custom handlers or claim all diagnostics are redacted. The trade-off is reduced expected 4xx detail until safe error codes/structured logging are implemented in P2-021/P2-022. Trusted overrides can re-enable disclosure; the packaged verifier checks rejected-marker absence with default inputs.

```mermaid
flowchart LR
  C[Untrusted local JSON request] --> J[Message conversion]
  J --> V[Jakarta argument validation]
  V -->|Accepted| P[Stateless preview handler]
  P --> R[Public JSON response]
  J -->|Unreadable / unsupported| E[Framework HTTP rejection]
  V -->|Constraint violation| E
```

## Alternatives and consequences

| Alternative | Assessment |
|---|---|
| Stateless preview using standard Jakarta constraints | Selected: shows body validation while preserving the configured GET and avoiding state/events. |
| Add input to GET solely to validate it | Distorts the existing read-only configuration resource and does not teach body deserialization. |
| POST to overwrite the configured objective | Introduces mutation/concurrency/persistence questions unrelated to the assigned lesson. |
| Hand-written if checks in the controller | Duplicates reusable validation metadata and mixes transport checks with successful behavior. |
| Annotations without a provider | May silently miss actual validation; use the managed starter and real negative HTTP checks. |
| Custom ControllerAdvice/error envelope now | Belongs to P2-021; retain framework statuses/errors for this task. |
| Broad log shutdown or raw rejected-value logging | Disables unrelated diagnosis or leaks input; narrow only the observed resolver category. |

The local service remains unauthenticated HTTP and echoes accepted public request text intentionally. Validation is not authentication, HTML sanitization, secrecy, full JSON schema validation, global redaction or a request-byte/rate limit. Do not send secrets or real personal data; do not expose the lab to untrusted networks. Constraint checks happen after parsing, so parser/connection/body budgets remain separate hardening work. SCA stays P2-032. No Kafka/DB/Actuator/image work is included.

## Verification, rollback and review

[Task learning](../../learning-notes/P2/P2-020.md) and [sanitized evidence](../../testing/evidence/P2-020-review.md) record actual checks and initial logging finding. Self-review is disclosed; no independent approval. Ordinary reviewed revert removes preview/provider/narrow log policy and restores prior verifier/docs after downstream review; run both builds. No durable data/schema/cache migration or shared-history rewrite.

Official sources reviewed 2026-12-04: [Spring MVC request bodies and validation](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/requestbody.html), [Boot validation](https://docs.spring.io/spring-boot/reference/io/validation.html), [NotBlank](https://jakarta.ee/specifications/bean-validation/3.1/apidocs/jakarta/validation/constraints/NotBlank.html), [Size](https://jakarta.ee/specifications/bean-validation/3.1/apidocs/jakarta/validation/constraints/Size.html), [Boot log levels](https://docs.spring.io/spring-boot/reference/features/logging.html). API reference 3.1 describes semantics; resolved API artifact is 3.1.1. Passing tests/resolution are not a vulnerability scan or broad compatibility certification.
