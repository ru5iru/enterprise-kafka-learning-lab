# ADR-0012: Spring Kafka, tested with an embedded broker

- **Status:** Accepted, task 10.
- **Decision:** The Spring application uses `spring-boot-starter-kafka`. Its tests use `spring-boot-starter-kafka-test`, whose `@EmbeddedKafka` starts a real Kafka broker inside the test JVM. We do not add Testcontainers.

## Why Spring Kafka

Task 8 wrote the producer, the poll loop, the commit and the shutdown by hand. Spring Kafka does the same jobs, so the next lesson can compare the two. Later services (task 12) are Spring Boot applications, and Spring Kafka is the usual way to use Kafka from them.

## Why an embedded broker for tests

The plan asks for tests against a real broker. `@EmbeddedKafka` runs the real Kafka broker code (KRaft mode) in the same process:

- `./mvnw verify` works on any computer without Docker running.
- It comes from the same family as the dependency we already need, so there is one new tool, not two.
- Tests start in seconds and need no cleanup.

## Alternatives

| Option | Why not (yet) |
|---|---|
| Testcontainers with the `apache/kafka` image | Closer to the lab broker, but needs Docker for every test run and adds a library. Reconsider if a test needs a feature the embedded broker lacks (for example a multi-broker cluster in task 13). |
| Mock the producer and consumer | Already done in task 8 for the plain clients. It cannot show partitions, offsets or error handling. |
| Use the Compose broker in tests | Tests would depend on a manually started service and on leftover data. |

## Consequences

- The embedded broker runs on a random port; the test points `spring.kafka.bootstrap-servers` at it.
- It does not copy the lab broker's settings. Behaviour that depends on those settings (for example disabled topic auto-creation) is checked by the lesson activities against the Compose broker instead.
