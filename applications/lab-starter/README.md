# Spring Boot learning starter

P2-014 creates the minimal non-web application for subsequent P2 lessons. It has no REST endpoint, Kafka client, database, Actuator or container image. It starts a Spring context, logs `Started LabStarterApplication`, then exits successfully because no server/worker holds the process open. A zero exit is expected here.

Keep editing in the existing Windows checkout. Run Java/Maven inside Ubuntu WSL with the [pinned environment](../../docs/development/wsl-setup.md). From repository root in WSL:

```bash
# Requires installed WSL JDK 25, unzip, sha256sum and HTTPS access to Central.
bash scripts/wsl/lab.sh sh mvnw --version
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
```

The first wrapper run downloads checksum-pinned Maven 3.10.2 into the Linux user's `.m2/wrapper/dists` cache. Do not use `mvnw.cmd` or install Windows build dependencies. The root POM still builds only the tooling probe; `-f` independently selects this application and locates its parent directly in the checkout. Always invoke from repository root through the launcher so relative settings and quality paths resolve. No `mvn install`, broker, Docker or PostgreSQL server is needed.

`clean verify` runs Enforcer, formatting, Checkstyle, Java 25 compilation, 14 JUnit tests and executable-JAR packaging. The tests cover full Boot context wiring/default properties, injected substitution/null rejection, missing/ambiguous bean failures, a CLI property override, blank/missing required configuration, and six profile-selection/precedence/failure tests. The CLI verifier checks reports, manifest, bytecode and scoped runtime libraries, launches the real JAR with a 30-second timeout, then confirms an invalid banner-mode option fails with a nonzero exit. It prints static result summaries rather than captured startup logs. It must run after the build; it does not compile the application.

P2-016 adds a constructor-injection exercise in the `learning` package. `LearningGuide` requires a `LearningObjectiveSource`; Spring discovers the guide and its sole implementation under the existing application package. P2-017 replaces the fixed implementation with `ConfiguredLearningObjective`, which receives the typed `StarterProperties` record. The default objective remains “Learn native Kafka clients before Spring Kafka.” No Kafka client is created. The guide keeps a final, non-null dependency, uses its single constructor without `@Autowired`, and never looks up collaborators from the context. Plain tests can supply a lambda instead. The full Boot test verifies real scan/wiring; isolated tests show context refresh fails with no source or two unqualified sources. See the historical [P2-016 rationale](../../docs/learning-notes/P2/P2-016.md) and current [configuration contract](../../docs/development/configuration.md#current-starter-configuration-p2-017).

Packaged `src/main/resources/application.properties` supplies the framework name `spring.application.name=kafka-lab-starter` and the public project setting `lab.starter.learning-objective`. An explicit `@EnableConfigurationProperties(StarterProperties.class)` registers the constructor-bound record; there is no scattered `@Value` lookup or duplicate Java default. Null/blank objective text fails startup with a field-only constructor message. This minimal invariant does not complete the broader typed-validation task P2-031.

From repository root inside WSL, these examples use only public synthetic values:

```bash
# Typed binding maps the kebab name to LAB_STARTER_LEARNINGOBJECTIVE (dash removed).
bash scripts/wsl/lab.sh env LAB_STARTER_LEARNINGOBJECTIVE='Synthetic environment objective' java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
bash scripts/wsl/lab.sh java -Dlab.starter.learning-objective='Synthetic JVM objective' -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar --lab.starter.learning-objective='Synthetic CLI objective'
```

Resolved objective text is not printed by the application; the tests and [recorded precedence probe](../../docs/testing/evidence/P2-017-review.md) assert the injected result. Among the sources exercised here, packaged defaults < added external file < OS environment < JVM system property < CLI. Use `spring.config.additional-location` to add a public external properties file while retaining defaults; `spring.config.location` replaces default search locations and can remove required settings. P2-018 adds the profiles described below. Never place secrets in these command-line examples, files in Git, record `toString()` output or environment dumps. Framework binding diagnostics may include rejected values; only non-sensitive learning metadata is supported here. See [P2-017 learning and limitations](../../docs/learning-notes/P2/P2-017.md).

P2-018 adds two explicit environment profiles. They override only public learning text; the base application name, typed record and bean graph remain shared. With no selection the original base objective remains and Spring uses its `default` fallback profile (there is no `application-default.properties`). `local` selects “Practice native Kafka client foundations in the local lab.”; `ci` selects “Verify repeatable Kafka learning experiments in CI.” Neither activates automatically, including on a CI runner. No profile is baked into Maven packaging, so the same JAR runs both.

```bash
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar --spring.profiles.active=local
bash scripts/wsl/lab.sh env SPRING_PROFILES_ACTIVE=ci java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
bash scripts/wsl/lab.sh java -Dspring.profiles.active=local -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
```

Startup logs identify the active profile; objective text stays unprinted. Selection precedence exercised in WSL is environment < JVM system property < CLI. For conflicting packaged values, `local,ci` selects the ci objective; `ci,local` selects local. A CLI objective overrides either profile. Added external base/profile files can override packaged profile values, so profile order alone does not describe all source precedence. Keep launch inputs and external files under trusted operator control.

A well-formed typo such as `locla` is accepted and falls back to the base objective, with `locla` still reported as active. There is no supported-profile allowlist. A malformed `invalid/profile` is rejected by Boot's enabled name validation. Do not put `spring.profiles.active` in a profile-specific file: Boot rejects that configuration. Neither profile is a production-security boundary, secret store or dependency selector. No insecure listener, credentials, debug logging or security switch is introduced. [P2-018 evidence](../../docs/testing/evidence/P2-018-review.md) records six tests, packaged startup checks and seven isolated JVM experiments, including rejected self-activation. The CI verifier checks both profile resources and actual packaged activation/normal exit; binding assertions run in the JUnit contexts. Roll back selection by removing its CLI/JVM option and `SPRING_PROFILES_ACTIVE`, plus any external overrides, then relaunch; no data migration or rebuild is needed for selection alone.

Do not launch the `.jar.original` file: it lacks Boot's executable dependency layout. If `java -jar` says no main manifest, check the explicit `repackage` execution. A formatting failure can be corrected with `bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply`, then review the diff and rerun verification. A checksum/TLS failure requires investigation; do not remove the checksum or disable TLS. Upstream wrapper trusts an existing cache directory, so protect that cache and rebuild a suspect installation in a fresh user-owned cache.

Rollback is an ordinary revert of the scoped application/bootstrap change, including its CI and tracking updates after dependency review. No persistent application state or schema exists. The wrapper cache is outside Git and is not deleted automatically. Avoid destructive cleanup of the shared Linux Maven dependency cache.

See [ADR-0015](../../docs/architecture/decisions/0015-minimal-spring-boot-starter.md), [learning note](../../docs/learning-notes/P2/P2-014.md) and [executed evidence](../../docs/testing/evidence/P2-014-review.md). The [P2-015 lifecycle guide](../../docs/development/application-lifecycle.md) explains startup, readiness, failure and shutdown with temporary WSL experiments. SCA (P2-032), dedicated testing lessons and containerization (P2-034) remain future work. Local WSL currently defaults to root; no non-root runtime claim is made.
