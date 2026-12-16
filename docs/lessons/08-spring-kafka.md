# The same flow in Spring Kafka

- **Before this:** [lesson 1](01-spring-app.md) (Spring), [lesson 6](06-java-clients.md) (plain clients), [lesson 7](07-partitions-keys-groups.md)
- **Afterwards you can:** send and read Kafka records from a Spring application, and name what Spring
  does for you that you did by hand in lesson 6
- **Plan task:** 10

## 1. What is it?

**Spring Kafka** is a library that puts the plain Kafka clients inside Spring. The application
`applications/spring-kafka-lab` takes an order over HTTP, stores it in Kafka, and a listener in the
same application reads it back:

```mermaid
flowchart LR
  C[curl] -->|POST /orders| H[OrderController]
  H --> S[KafkaOrderSender<br/>KafkaTemplate]
  S -->|key = customer| T[(topic spring-orders<br/>3 partitions)]
  T --> L[OrderListener<br/>@KafkaListener]
  L --> P[ProcessedOrders]
  C -->|GET /orders| H
```

## 2. Why do we need it?

Lesson 6's code worked, but you wrote the poll loop, the commit, the shutdown hook and the settings
yourself. Every service would repeat that. Spring Kafka does it once, in a tested way. The risk is
that you stop knowing what happens underneath, so this lesson keeps comparing.

## 3. How does it work?

| You did this by hand (lesson 6) | Spring does this now |
|---|---|
| `new KafkaProducer<>(settings)` | Builds the producer from `spring.kafka.*` properties; `KafkaTemplate` wraps it |
| `producer.send(record, callback)` | `template.send(...)` returns a future; you decide whether to wait |
| `ClientSettings` class | `application.properties` |
| `RecordLoop`: subscribe, poll, handle, commit | `@KafkaListener` on a method; a listener container runs the loop |
| `commitSync()` after the work | The container commits after your method returns |
| Skip a rejected record, log, go on | `DefaultErrorHandler`: retry, then log and skip |
| Shutdown hook, `wakeup()`, `close()` | The container stops with the application context |
| Create the topic with `kafka-topics.sh` | A `NewTopic` bean; Spring creates the topic at startup |
| JSON by hand | We still do that: `JsonMapper` turns an `OrderEvent` into a string |

What Spring does **not** do for you: decide when a send has really succeeded. `send` still returns
before the broker answers. `KafkaOrderSender` waits for the answer and turns every kind of failure
into one exception, which the controller turns into an HTTP 503.

## 4. Where does it fit in this project?

This is the first piece of the real system. In task 12 it becomes the Order service, one of four.
For now it only stores orders and reads them again.

## 5. How is it built here?

Files in `applications/spring-kafka-lab/src/main/java/.../springkafka`:

| File | Job |
|---|---|
| `OrderController` | `POST /orders` (validated), `GET /orders`, and the 503 answer |
| `KafkaOrderSender` | Sends with `KafkaTemplate`, key = customer, waits for the answer |
| `OrderListener` | `@KafkaListener`: reads the JSON, "processes" the order |
| `ErrorHandling` | Two retries 200 ms apart, then log and skip |
| `OrderTopics` | Declares the topic `spring-orders` with 3 partitions |
| `ProcessedOrders` | The last 100 orders processed, in memory only |

The settings are in `application.properties`, with the reasons in comments. They are the same ones
as in lesson 6 (`acks=all`, idempotence, short timeouts).

**Tests.** `OrderControllerTest` checks the HTTP behaviour with a fake sender (6 tests).
`OrderFlowTest` runs the whole flow against a real Kafka broker that `@EmbeddedKafka` starts inside the
test (3 tests). The reasons are in [ADR-0012](../architecture/decisions/0012-spring-kafka-and-embedded-broker.md).
This is the one new library in this task: `spring-boot-starter-kafka`, and for tests
`spring-boot-starter-kafka-test`.

## 6. What happens behind the scenes?

- At startup Spring Boot reads `spring.kafka.*` and creates the producer factory, the template, the
  consumer factory and the listener container. `KafkaAdmin` creates the topics from `NewTopic` beans.
  This works although the lab broker has automatic topic creation switched off: the application asks
  for the topic explicitly.
- The listener container has its own thread (named `...#0-0-C-1` in the log) that polls in a loop.
  Your `onOrder` method runs on that thread. A slow method delays all reading.
- If `onOrder` throws, the container does not commit. The error handler asks for the same record again
  (a "seek back"), up to the retry limit, then logs and moves on. Only then is the position saved.
- Spring Kafka also turns off the client's auto-commit for you.

## 7. Try it

Requirements: the build from lesson 3 (`bash scripts/wsl/lab.sh sh mvnw clean verify`) and Docker. In
the commands, `APP` means `applications/spring-kafka-lab/target/spring-kafka-lab-0.1.0-SNAPSHOT.jar`.
Outputs come from a real run; ids differ.

### Activity 1: run the tests

**Do:**

```bash
bash scripts/wsl/lab.sh sh mvnw test -pl applications/spring-kafka-lab
```

**Expect** a lot of Kafka broker log lines, then `Tests run: 3` for `OrderFlowTest`, `Tests run: 6` for
`OrderControllerTest`, `Tests run: 9, Failures: 0` and `BUILD SUCCESS`.

**Why:** the broker lines are the embedded broker starting and stopping inside the test. No Docker was
needed for this step.

### Activity 2: start the broker and the application

**Do:**

```bash
docker compose -f infrastructure/compose/kafka.yml down -v
docker compose -f infrastructure/compose/kafka.yml up -d --wait
bash scripts/wsl/lab.sh java -jar APP
```

(The application keeps running; open a second terminal for the next steps.) Then:

```bash
scripts/lab/kafka.sh kafka-topics.sh --describe --topic spring-orders
```

**Expect** `Started SpringKafkaLabApplication in about 4 seconds` in the first terminal, and in the
second `PartitionCount: 3` with partitions 0, 1 and 2.

**Why:** you never created this topic. Spring did, from the `NewTopic` bean, and the broker allowed it
because the request came through the admin interface, not from a producer sending to an unknown name.

### Activity 3: send orders and see them processed

**Guess first:** which partitions will `alice`, `bob` and `carol` use? (Lesson 7 has the answer.)

**Do:**

```bash
for c in alice bob alice carol alice; do
  curl -s -H 'Content-Type: application/json' -d "{\"customer\":\"$c\",\"item\":\"book\"}" localhost:8081/orders; echo
done
curl -s localhost:8081/orders
```

**Expect** five answers of this shape, then the list:

```text
{"orderId":"fc9cf775-...","topic":"spring-orders","partition":0,"offset":0}
{"orderId":"ac3708c6-...","topic":"spring-orders","partition":0,"offset":1}
{"orderId":"323a8a4f-...","topic":"spring-orders","partition":0,"offset":2}
{"orderId":"3ac0c900-...","topic":"spring-orders","partition":2,"offset":0}
{"orderId":"382e2026-...","topic":"spring-orders","partition":0,"offset":3}
```

The partitions are 0, 0, 0, 2, 0 and the offsets 0, 1, 2, 0, 3. The application log shows
`processed order ... from spring-orders-0 offset 0` for each, and `GET /orders` lists them with the
same partition and offset.

**Why:** the answer to the POST is what the callback gave in lesson 6: partition and offset, so the
client knows the order is stored. The same customer always goes to the same partition (lesson 7),
and `alice` and `bob` share partition 0, exactly as before. The listener reads the same records
afterwards.

### Activity 4: invalid orders never reach Kafka

**Do:**

```bash
curl -s -w '\n[http %{http_code}]\n' -H 'Content-Type: application/json' -d '{"customer":" ","item":"book"}' localhost:8081/orders
curl -s -w '\n[http %{http_code}]\n' -H 'Content-Type: application/json' -d '{"customer":"alice"}' localhost:8081/orders
```

**Expect** for both: `{"detail":"Invalid request content.","status":400,"title":"Bad Request"}` and
`[http 400]`.

**Why:** validation (lesson 1) rejects the request in the controller, before `KafkaTemplate` is
called. The answer says nothing about which field was wrong; that is a deliberate choice, as in the
starter app.

### Activity 5: an order that cannot be processed

**Do:**

```bash
curl -s -H 'Content-Type: application/json' -d '{"customer":"poison","item":"book"}' localhost:8081/orders; echo
curl -s -H 'Content-Type: application/json' -d '{"customer":"dave","item":"book"}' localhost:8081/orders; echo
scripts/lab/kafka.sh kafka-consumer-groups.sh --describe --group spring-lab
```

Look at the application log.

**Expect** both POSTs to answer with a normal `201` (Kafka stored them). In the log:

```text
ERROR Backoff FixedBackOffExecution[interval=200, currentAttempts=3, maxAttempts=2] exhausted for spring-orders-0@4
Caused by: java.lang.IllegalArgumentException: order c779ff75-... cannot be processed
```

and `dave`'s order is processed normally. The group description shows `CURRENT-OFFSET 5`,
`LOG-END-OFFSET 5`, `LAG 0` for partition 0 (and 1 and 1 for partitions 1 and 2).

**Why:** the listener threw for the poison order. The error handler tried it twice more (three
attempts), gave up (`exhausted for spring-orders-0@4` means partition 0, offset 4), logged, and the
container went on and saved the position past it. This is the same choice as `RecordLoop` made in
lesson 6: the record is lost to this consumer, and it did not block the others. Task 15 sends such
records to a dead-letter topic instead.

### Activity 6: when Kafka is down

**Do:**

```bash
docker compose -f infrastructure/compose/kafka.yml stop kafka
time curl -s -w '\n[http %{http_code}]\n' -H 'Content-Type: application/json' -d '{"customer":"alice","item":"book"}' localhost:8081/orders
docker compose -f infrastructure/compose/kafka.yml start kafka
```

**Expect** after five to eight seconds:

```text
{"detail":"Kafka did not confirm the order. Nothing was stored; try again later.","status":503,"title":"Order not stored"}
[http 503]
```

and a log line `WARN ORDER_NOT_STORED reason=...` (in our runs `Send failed` or a timeout). After you
start the broker again, POST once more; in our runs the very next try returned `201`. If yours
fails, wait a few seconds and retry.

**Why:** the client could not reach the broker and gave up within the limits we set
(`max.block.ms`, `delivery.timeout.ms`). The application did not say "created". It answered 503, so
the caller knows to try again. Whether the time is five or eight seconds depends on where the client
failed: inside `send` or while waiting for the answer. Our first version only handled the second case
and answered 500 for the first, which the lesson check caught. Both are now the same 503. When the
broker came back nobody restarted the application: the clients reconnect on their own.

### Activity 7: stop the application

**Do:** in the first terminal press **Ctrl+C**, then:

```bash
scripts/lab/kafka.sh kafka-consumer-groups.sh --describe --group spring-lab
```

**Expect** log lines like:

```text
INFO spring-lab: partitions revoked: [spring-orders-0, spring-orders-1, spring-orders-2]
INFO spring-lab: Consumer stopped
INFO Graceful shutdown complete
INFO [Producer clientId=spring-kafka-lab-producer-1] Closing the Kafka producer with timeoutMillis = 30000 ms.
```

and for the group: `Consumer group 'spring-lab' has no active members.` with `LAG 0` everywhere.

**Why:** the container left the group and the producer was closed, without any hook of ours. In one
of our runs the lag was 1 at this point: the last order was stored and the application was stopped
before the listener had read it. That record is read at the next start. Nothing is lost, but it
shows that "stored" and "processed" are different moments. Wait for `GET /orders` to show the order
before you stop, if you want to see lag 0.

## 8. Common mistakes

| Symptom | Cause | Fix |
|---|---|---|
| `Connection to node -1 could not be established` | Broker not running, or the wrong address | `docker compose ... ps`; the default is `localhost:9094` |
| Topic missing at startup | The broker does not create topics on demand | Declare it with a `NewTopic` bean |
| 201 returned but the order is not processed | `send` was not waited on, or the listener failed | Wait on the future; read the listener log |
| The listener gets a `String` but expects an object | No deserializer configured for objects | Convert yourself, as here, or configure a JSON deserializer |
| A slow listener makes everything late | The method runs on the polling thread | Keep it short; later tasks use more consumers or threads |
| Tests fail with port or timeout errors | The embedded broker needs a few seconds | Allow time; do not shorten the 30-second waits |

## 9. Check yourself

1. Which lesson 6 class does `@KafkaListener` replace, and what does it still leave to you?
2. Why does the controller answer 503 and not 201 when Kafka is down?
3. The listener throws for one order. Is the position saved past it? Where in the output did you see that?
4. Why does `OrderFlowTest` use `@EmbeddedKafka` and not the Compose broker?
5. **Exercise:** change `ErrorHandling` so a record is tried five times, 500 ms apart. Predict how
   long the poison order takes, then measure it from the log timestamps.

<details><summary>Answers</summary>

1. `RecordLoop`. The work in the method, and the decision what to do with failures.
2. The order was not stored, and the caller must be able to tell. 201 would be a lie.
3. Yes: after `exhausted ... @4` the group showed offset 5 for partition 0, equal to the log end.
4. It needs no manual setup and runs anywhere `mvnw verify` runs; see ADR-0012.
5. `new FixedBackOff(500L, 4L)` (4 retries after the first attempt = 5 tries), so about 2 seconds
   between the first and the last attempt.

</details>

## Words introduced

KafkaTemplate, listener container, `@KafkaListener`, error handler, backoff, embedded broker. They
are in the [glossary](../GLOSSARY.md).
