# ADR-0016: Loopback learning-objective HTTP endpoint

- **Status:** Accepted, 2026-12-04.
- **Related task:** P2-019 — Create REST endpoint.
- **Decision makers:** Executing agent within the owner's authorized task workflow.
- **Scope:** Local learning starter; evolves ADR-0015's initial non-web runtime. Independent build/wrapper decisions remain applicable.

## Context

P2-018 provides typed public learning metadata and environment overlays. The next assigned task needs an actual HTTP resource. Adding a servlet starter changes process lifetime and creates a network trust boundary; the old “starts then exits” verifier would reject correct web behavior and could leave a server behind. The phase-wide deliverable does not authorize a business service, Kafka client or container here.

## Decision

Replace the direct base starter with `org.springframework.boot:spring-boot-starter-webmvc`, managed by the existing Boot 4.2.0 BOM. Keep Java 25/Maven 3.10.2 and all plugin pins. Actual WSL runtime dependency resolution gives Spring Framework/webmvc 7.1.0, embedded Tomcat 11.0.27, Jackson core/databind 3.1.8 with annotations 2.21. Do not override these versions individually or add another repository. The starter transitively retains the base starter; no need to declare it twice. These resolved versions and passing builds establish the exercised combination, not a vulnerability-free certification.

Add one `@RestController` below the existing component-scan root. Constructor-inject `LearningGuide`; `GET /api/learning-objective`, producing `application/json`, returns a nested immutable `LearningObjectiveResponse` record with one `objective` field. This small transport representation avoids returning configuration/environment internals; it does not introduce a domain/DTO architecture or complete P2-030. Use Boot's standard JSON converter, no string-built JSON, manual servlet registration, custom MVC configuration or `@EnableWebMvc`.

Package `server.address=127.0.0.1` in base properties; retain Boot's default 8080 port. Profiles override only public objective text and inherit binding. Tests use port 0 and discover the assigned port. The listener is unauthenticated HTTP for local study. Higher-precedence trusted inputs can override the address; WSL/host forwarding may affect reachability. Loopback is a default exposure reduction, not identity, authorization, namespace isolation or production readiness. Do not expose it to untrusted networks or place sensitive text in this now-public setting.

```mermaid
flowchart LR
  C[Local HTTP client] -->|GET over loopback| T[Embedded Tomcat / DispatcherServlet]
  T --> R[LearningObjectiveController]
  R --> G[LearningGuide]
  G --> P[Existing configured objective source]
  R -->|Response record / JSON converter| C
```

Successful launch now stays running. The test/verifier owns each context/process and closes or SIGTERMs only that resource. Keep configuration/profile tests non-web explicitly; two servlet-context tests exercise the actual socket. Packaged verification checks JAR/runtime scope, base/local/ci and escaped public JSON, HTTP negatives, loopback sockets, continued service, bounded shutdown and occupied-port failure. Capture raw logs in a temporary restricted file, read through a separate handle, publish fixed summaries, and discard the file. No arbitrary process killing or detached persistent server.

## Rationale and alternatives

| Alternative | Assessment |
|---|---|
| Boot-managed MVC/Tomcat | Selected: direct Spring learning path, ordinary blocking request/response and managed compatible dependencies. |
| WebFlux/Netty | Unnecessary reactive execution model for a synchronous public string; adds a second concurrency lesson prematurely. |
| JDK HTTP server / manual JSON | Small but bypasses Spring MVC learning and invites escaping/content-type errors. |
| POST Order API with validation/events | Introduces later request validation, business and Kafka tasks; outside scope. |
| Return the properties record/environment | Risks accidental disclosure as configuration grows; return only the intentionally public field. |
| Bind all interfaces | Convenient external access but unnecessary exposure of an unsecured lab; default to loopback. |
| Fixed test port or reserve-then-release port | Can collide or race; let the server bind port 0, then discover it. |
| Add starter-test/MockMvc immediately | Useful later; existing JUnit and JDK HttpClient can prove this small wire contract without new test libraries. |

## Consequences

A new network listener and server/JSON dependencies increase attack surface and process lifetime. Default framework HTTP errors are used; no global exception handler, auth, TLS, CORS, health, metrics, body validation or load/security certification. Boot includes some servlet/WebSocket/EL libraries transitively; no WebSocket endpoint is configured. P2-020/P2-021/P2-023/P2-024/P2-032 and later security phases own their remaining work. Existing public configuration, profile fallback and operator trust limitations still apply.

Rollback is a reviewed task revert restoring the old dependency/runtime checks, then both clean builds. No durable data/schema exists; preserve shared caches and published history. Changes after downstream REST tasks need dependency review.

## Validation and review

See [learning record](../../learning-notes/P2/P2-019.md) and [executed evidence](../../testing/evidence/P2-019-review.md). Author/agent self-review is disclosed; no independent approval claimed. Source/version decisions are supported by official Boot 4.2.0 [servlet support](https://docs.spring.io/spring-boot/reference/web/servlet.html), [Spring REST guide](https://spring.io/guides/gs/rest-service/) and [web-server context API](https://docs.spring.io/spring-boot/api/java/org/springframework/boot/web/server/context/WebServerApplicationContext.html), reviewed 2026-12-04, plus actual dependency-tree/build/package results. SCA remains P2-032.
