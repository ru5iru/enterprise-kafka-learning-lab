# Configuration conventions

Keep configuration separate from code and expose a small typed, validated set per capability. Use framework-supported property names for framework settings and `lab.<service>.*` for project-owned settings when services exist. Prefer canonical lowercase dotted/kebab names. Examples `lab.order.timeout=2s` and `lab.order.retry.attempts=3` illustrate binding syntax only; they are not approved runtime timeout/retry budgets or SLOs.

Use typed @ConfigurationProperties plus validation when Spring is introduced, rather than scattered string lookups. Validate required values, supported modes, non-empty safe names, numeric ranges, positive duration/size units and cross-field constraints before clients/listeners start. Invalid/missing security settings must fail closed; do not substitute changeme credentials or silently enable weaker authentication. Production-like profiles are not a security boundary.

## Sources and precedence

For normal allowed runtime inputs, Spring's higher-precedence source overrides lower ones: packaged defaults < external configuration data < OS environment < Java system properties < command-line arguments. This is a selected subset, not the complete framework list (tests and other supported sources have their own order). Document the actual enabled sources and active profile; do not assume file location or a profile implies trust. Recheck exact framework behavior when the application is implemented.

Environment mapping follows actual binding rules, not a guessed underscore convention: `lab.order.retry.attempts` maps to `LAB_ORDER_RETRY_ATTEMPTS`. For kebab names, Spring's documented environment conversion removes dashes after converting dots; list/index names have additional rules. Test real binding/precedence for every externally configurable contract later.

## Secrets and WSL boundary

Commit only safe defaults and sanitized examples. Keep credentials outside Git, command-line arguments, images and raw logs; prefer reviewed secret-file/provider injection when available. Do not log resolved config objects or full environment/connection dumps. Environment variables are not inherently secret storage and can be exposed through diagnostics. Validate/report safe field names/error codes without values.

The current project launcher configures public tool paths only. Real local secret files should stay outside this checkout with reviewed Linux ownership/permissions; Windows-mounted files have different permission semantics, so chmod alone must not be assumed equivalent. No secret file/provider, application profile or credentials are created by this standard.

Keep bootstrap endpoints/listeners explicitly reviewed for the active environment; no auto-topic/resource creation or public listener should be enabled merely because defaults exist. Bound retries/timeouts/queues and define rollback/migration of changed property names before using them. Avoid renaming a setting without checking files, env, command-line, tests and deployment consumers.

Documentary review covered valid typed syntax, missing required input, malformed units/ranges, competing sources, profile confusion and sensitive diagnostics. None was an executed Spring binding test. [Evidence](../testing/evidence/P1-031-review.md) distinguishes requirements from implementation. Actual binding, startup, negative and precedence tests belong to owning service tasks; rollback here is a reviewed policy correction.

## Current starter configuration (P2-017)

The independent non-web starter now implements one project setting plus a framework application name in `applications/lab-starter/src/main/resources/application.properties`. The earlier P1 policy review above remains historical; actual binding evidence is [P2-017](../testing/evidence/P2-017-review.md).

| Key | Packaged default | Consumer / constraint |
|---|---|---|
| `spring.application.name` | `kafka-lab-starter` | Framework metadata; not a listener address or identity credential. |
| `lab.starter.learning-objective` | `Learn native Kafka clients before Spring Kafka.` | `StarterProperties` record, injected through `ConfiguredLearningObjective` into `LearningGuide`; required, non-blank public text. |

`@EnableConfigurationProperties` explicitly registers the record for typed constructor binding. The record is not a regular `@Component`; its single canonical constructor needs no extra `@ConstructorBinding`. The existing compiler retains parameter names. A compact-constructor invariant rejects null/blank without embedding the input value in its own error message. No Bean Validation provider or metadata processor was added. Full constraint/unknown-setting/security validation remains P2-031; in particular, unrecognized settings are not rejected by default, so a typo may leave the packaged default effective.

The five-source WSL experiment verifies packaged defaults < added external file < OS environment < JVM system property < CLI, using typed record and injected-guide values. This is the exercised subset, not the complete Boot precedence list. The environment spelling for this kebab key is **`LAB_STARTER_LEARNINGOBJECTIVE`**: dots become underscores and the dash is removed. JVM `-D` options go before `-jar`; application `--` options follow the JAR. Keep using the root-working-directory WSL launcher so relative file paths remain predictable.

`spring.config.additional-location` augments config data; `spring.config.location` replaces default locations. An optional missing replacement file still leaves the objective missing: optionality of a file is not optionality of the required setting. Startup tests verify this and blank override rejection. P2-018 profile overlays are described below; no secret is configured. Examples contain only synthetic public values; never use CLI or record dumps for secrets. Framework failure diagnostics can include rejected values even though the compact-constructor message omits them, and generated record `toString()` is not a redaction mechanism.

Rollback is an ordinary task revert followed by both builds. The local fixed provider was renamed when it became configurable; use `clean verify` to avoid stale deleted class files producing duplicate candidates. There is no schema/data migration or external consumer to update, and shared caches should not be deleted. See [starter commands](../../applications/lab-starter/README.md) and [learning note](../learning-notes/P2/P2-017.md).

## Current environment profiles (P2-018)

Profile-specific files supplement the existing base properties. Only `lab.starter.learning-objective` differs; `spring.application.name` and the typed constructor-injection graph remain common.

| Runtime selection | Resource | Effective public objective without external overrides |
|---|---|---|
| None; default fallback | `application.properties` only; no default-specific file | Learn native Kafka clients before Spring Kafka. |
| `local` | `application-local.properties` | Practice native Kafka client foundations in the local lab. |
| `ci` | `application-ci.properties` | Verify repeatable Kafka learning experiments in CI. |

Activate explicitly with `SPRING_PROFILES_ACTIVE`, `-Dspring.profiles.active` before `-jar`, or `--spring.profiles.active` after the JAR. The exercised precedence is environment < system property < CLI, with replacement of the active list. No active/default/include/group property is committed; CI does not activate `ci` implicitly. Runtime Spring profiles select configuration; Maven build profiles select build behavior and are not used here. `@Profile` can conditionally select beans, but these overlays need the same beans, so no annotation or alternate provider is necessary.

With the two files at the same packaged location, the last listed profile wins a conflicting objective. Higher-precedence CLI values still override that result. External base properties can override packaged profile properties; an external local file at the same added directory can override its base file. These are tested cases, not a complete guarantee for arbitrary location groups/imports. A profile-specific file must not activate another profile with `spring.profiles.active`; the WSL failure probe observes `InvalidConfigDataPropertyException`. Name validation remains enabled: malformed `invalid/profile` fails, but a valid unknown `locla` remains active and uses the base value. Monitor the selected environment and resolved non-sensitive behavior; no profile allowlist is implemented.

Profiles do not authenticate operators, isolate secrets or establish production readiness. Only public text is stored; never add credentials to these examples, enable weaker authentication based on a profile name, or dump bound records/environment for diagnosis. Future Kafka client endpoints and TLS/ACL settings need their own constraints and verification. Broader typed validation remains P2-031; SCA P2-032; Kafka/security experiments P3/P9. Profile groups, conditional beans and deployment controls are not implemented by this task.

Remove all active-profile inputs and external overrides to restore base behavior without rebuilding. To revert implementation, make an ordinary reviewed task revert and rerun both builds plus starter verifier; no durable state or schema exists. See [commands](../../applications/lab-starter/README.md), [learning record](../learning-notes/P2/P2-018.md) and [executed evidence](../testing/evidence/P2-018-review.md).

## HTTP boundary (P2-019)

The same typed objective is now intentionally public at `GET /api/learning-objective`. A dedicated response record exposes only `objective`, rather than the complete settings object or environment. JSON encoding is delegated to the managed framework converter. Never put credentials, sensitive endpoint addresses, personal data or private notes into this public property.

Base config adds `server.address=127.0.0.1`; the framework default port is8080. Profiles inherit the address and may still select public text. Higher-precedence sources can override address/port, so this is a safe local default rather than enforced isolation. WSL forwarding/network mode and host firewall remain environmental considerations. The packaged verifier inspects the actual listener (including normalized IPv4-mapped IPv6 notation) and rejects wildcard binding. Tests bind port 0 and discover it after startup; no reserve/release race. Startup collision fails instead of selecting a different fixed port silently.

Unlike the initial non-web starter, normal HTTP startup remains running until stopped. Binding/profile-only tests explicitly disable web mode; real-server tests and the packaged verifier cover actual HTTP behavior and controlled cleanup. Existing P2-017/P2-018 evidence stays historical. Full request/configuration/security validation, custom error handling, authentication and TLS are deferred to their owning tasks; the JSON representation is not a redaction system. See [ADR-0016](../architecture/decisions/0016-loopback-learning-http-endpoint.md) and [P2-019 evidence](../testing/evidence/P2-019-review.md).

## Request constraints versus configuration (P2-020)

The additive POST preview validates its own request record with NotBlank/Size(max 160) after JSON conversion. It neither changes the configured GET value nor applies its 160-unit request limit to StarterProperties. The managed validation starter is now present, but broader typed-configuration validation is still P2-031. Base properties also narrow the observed value-bearing DefaultHandlerExceptionResolver logger to ERROR; see [logging evidence and trade-off](logging.md#observed-request-validation-logging-p2-020). This property can be overridden by trusted sources and is not universal redaction. [Preview contract](../../applications/lab-starter/README.md#validated-preview-p2-020).
