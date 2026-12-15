# Producer and consumer in Java

- **Before this:** [lesson 5](05-first-message.md) (a running broker) and [lesson 2](02-java-for-kafka.md)
- **Afterwards you can:** write and run a Java producer and consumer, and say when a record is
  really sent and really processed
- **Plan task:** 8

## 1. What is it?

Lesson 5 used Kafka's command-line tools. Real applications use a **client library**: Java code that
does the same things. We use the plain Kafka library (`kafka-clients`), without Spring. Spring Kafka
in [task 10](../roadmap/PLAN.md) is built on top of it, so you will know what Spring does for you.

The code lives in `applications/kafka-clients`.

## 2. Why do we need it?

A producer that ignores problems is dangerous: lesson 5 showed a send to a missing topic that still
ended with exit code 0. Two questions decide whether an application can be trusted:

- **When is a record really sent?** Not when you call `send`.
- **When is a record really processed?** Not when you receive it.

This lesson answers both with code you can run.

## 3. How does it work?

**Sending.** `producer.send(...)` only puts the record in a buffer and returns at once. A background
thread sends it. When the broker answers, the client calls your **callback**.

```mermaid
sequenceDiagram
  participant App
  participant Client as Producer client
  participant Broker
  App->>Client: send(record, callback)
  Client-->>App: returns immediately
  Client->>Broker: batch of records
  Broker-->>Client: acknowledgement (or error)
  Client->>App: callback(metadata, error)
```

A record is **really sent** when the callback runs with no error. With `acks=all` this means every
in-sync copy has it.

**Reading.** A consumer calls `poll` in a loop, gets a batch, does its work, then **commits**: saves
its position in Kafka.

```mermaid
flowchart LR
  A[poll] --> B[do the work] --> C[commit the position] --> A
```

A record is **really processed** when the work is done *and* the position is saved. Commit before the
work and a crash loses records (**at most once**). Commit after the work and a crash repeats some
(**at least once**). We commit after.

## 4. Where does it fit in this project?

These classes are the plain-Java version of what Spring Kafka will do in task 10. The small command
line (`LabClients`) exists only so you can try them.

## 5. How is it built here?

| File | Job |
|---|---|
| `ClientSettings` | Every producer and consumer setting, each with a comment giving the reason |
| `OrderProducer` | `send` with a callback that counts stored and failed records |
| `RecordLoop` | The poll, work, commit loop, with `stop()` for shutdown |
| `LabClients` | `produce` and `consume` commands, exit codes, the shutdown hook |

The settings that matter most:

- `acks=all` and `enable.idempotence=true`: wait for all copies, and never store a retried record twice.
- `max.block.ms=5000`, `delivery.timeout.ms=10000`: fail in seconds so you can watch it happen.
- `enable.auto.commit=false`: we commit ourselves, after the work.
- `auto.offset.reset=earliest`: a new group starts at the oldest record.

Tests use `MockProducer` and `MockConsumer`, fakes that come with the Kafka library. They run
without a broker, so they are fast and always available. Task 10 also tests against a real broker.

The broker has a second address for programs outside Docker (`localhost:9094`, see
`kafka.yml`). A client first asks the broker "who is where?" and is then told to reconnect to the
**advertised** address, so that address must work from where the client runs.

## 6. What happens behind the scenes?

- The producer collects records into **batches** per partition and sends a batch when it is full or
  after a short wait.
- With idempotence on, each record carries a producer id and a sequence number. If the
  acknowledgement is lost and the producer retries, the broker sees the same sequence number and drops
  the duplicate.
- The consumer sends regular heartbeats to its group. `commitSync` stores the next offset to read in
  `__consumer_offsets`, the internal topic from lesson 5.
- `close()` on the producer first sends what is still buffered. On the consumer it tells the group it
  is leaving, so the others do not wait for a timeout.

## 7. Try it

Requirements: the broker from lesson 5 is running, and the project is built
(`bash scripts/wsl/lab.sh sh mvnw clean verify`). In the commands below, `JAR` means
`applications/kafka-clients/target/kafka-clients-lab-0.1.0-SNAPSHOT.jar`. Each is run as
`bash scripts/wsl/lab.sh java -jar JAR ...`. Output is from a real run (Ubuntu); order of lines may
vary.

### Activity 1: run the tests

**Do:**

```bash
bash scripts/wsl/lab.sh sh mvnw test -pl applications/kafka-clients
```

**Expect** `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

**Why:** three tests check the producer (acknowledged, refused by the broker, refused by the client)
and four check the loop (saves after the work, does not save when told not to, skips a bad record,
stops when asked).

### Activity 2: start clean and send five records

**Do:**

```bash
docker compose -f infrastructure/compose/kafka.yml down -v
docker compose -f infrastructure/compose/kafka.yml up -d --wait
scripts/lab/kafka.sh kafka-topics.sh --create --topic orders --partitions 1
bash scripts/wsl/lab.sh java -jar JAR produce orders 5
```

**Expect:**

```text
INFO OrderProducer - stored orders-0 offset 0 key=bob
INFO OrderProducer - stored orders-0 offset 1 key=carol
INFO OrderProducer - stored orders-0 offset 2 key=alice
INFO OrderProducer - stored orders-0 offset 3 key=bob
INFO OrderProducer - stored orders-0 offset 4 key=carol
INFO LabClients - acknowledged=5 failed=0
```

**Why:** each `stored` line is a callback with no error, so these five are really sent. The program
prints the total only after `close()`, which waits for the answers.

### Activity 3: when is a record "processed"?

**Guess first:** you read the same five records twice. Will the second read see them?

**Do:**

```bash
bash scripts/wsl/lab.sh java -jar JAR consume orders g1 5 --no-commit
bash scripts/wsl/lab.sh java -jar JAR consume orders g1 5 --no-commit
```

**Expect** both runs to print the same five `read` lines and `handled=5 skipped=0`.

**Why:** `--no-commit` skips the position save, so for Kafka nothing was ever finished. The group
starts from the beginning each time. This is what happens after a crash between work and commit: the
work is repeated. Your work must therefore be safe to repeat (**idempotent**).

**Do:** now let it save:

```bash
bash scripts/wsl/lab.sh java -jar JAR consume orders g1 5
bash scripts/wsl/lab.sh java -jar JAR consume orders g1 5
scripts/lab/kafka.sh kafka-consumer-groups.sh --describe --group g1
```

**Expect** the first run to read five records. The second prints only
`INFO LabClients - handled=0 skipped=0` after about five seconds of waiting. Then:

```text
GROUP           TOPIC           PARTITION  CURRENT-OFFSET  LOG-END-OFFSET  LAG
g1              orders          0          5               5               0
```

**Why:** the first run saved offset 5. The second run started there and found nothing new; it gave
up after five empty polls. Lag 0 means the group is caught up.

### Activity 4: a record that cannot be processed

**Do:** add a record the handler rejects (the handler refuses the value `poison`), then read it:

```bash
echo poison | scripts/lab/kafka.sh kafka-console-producer.sh --topic orders
bash scripts/wsl/lab.sh java -jar JAR consume orders g2 6
```

**Expect** the five normal `read` lines, then:

```text
WARN RecordLoop - skipped orders-0 offset 5: value is poison
INFO LabClients - handled=5 skipped=1
```

**Why:** `RecordLoop` catches `RecordRejectedException`, logs the topic, partition and offset (never
the content) and goes on, so one bad record does not block the rest. The price: this consumer
never sees that record again. Real systems send it to a **dead-letter topic** (a later task). Notice
the other choice we did **not** make: stopping the whole loop on the first bad record.

### Activity 5: when sending fails

**Do:**

```bash
bash scripts/wsl/lab.sh java -jar JAR produce ordres 2
echo "exit code: $?"
bash scripts/wsl/lab.sh java -jar JAR produce orders 1 --bad-broker
echo "exit code: $?"
```

**Expect:**

```text
ERROR OrderProducer - NOT stored key=bob reason=org.apache.kafka.common.errors.TimeoutException: Topic ordres not present in metadata after 5000 ms.
ERROR OrderProducer - NOT stored key=carol reason=...same...
INFO LabClients - acknowledged=0 failed=2
exit code: 1
```

and for the second command `NOT stored key=bob reason=...Topic orders not present in metadata after
5000 ms.`, `acknowledged=0 failed=1`, `exit code: 1`.

**Why:** compare with lesson 5, where the same mistake ended with exit code 0. Here the callback (or
the client's immediate refusal) is counted and the program reports it through its exit code, so a
script or a person notices.

Look closely at the two messages. A **mistyped topic** and an **unreachable broker** give nearly the
same text: "not present in metadata". The client could not obtain the topic's details in time, and
from the outside both look alike. When you see this message, check two things: the topic name, and
whether the broker address is reachable.

### Activity 6: stop cleanly

**Do:** in one terminal, start a consumer that waits for ten minutes of silence:

```bash
bash scripts/wsl/lab.sh java -jar JAR consume orders g3 1000 --idle-seconds 600
```

Wait until it has printed its `read` lines, then press **Ctrl+C**.

**Expect** (in the CI run the stop signal was `kill -TERM`, which takes the same path):

```text
WARN RecordLoop - skipped orders-0 offset 5: value is poison
INFO LabClients - shutdown signal received
INFO RecordLoop - stop requested, leaving the loop
INFO LabClients - handled=5 skipped=1
INFO LabClients - consumer closed
```

Then run:

```bash
scripts/lab/kafka.sh kafka-consumer-groups.sh --describe --group g3
```

**Expect** `CURRENT-OFFSET 6`, `LOG-END-OFFSET 6`, `LAG 0` and `no active members`.

**Why:** Ctrl+C triggers the JVM's **shutdown hook**. The hook calls `consumer.wakeup()`, the one
consumer method that is safe to call from another thread, which makes the blocked `poll` throw
`WakeupException`. The loop leaves, the program closes the consumer (leaving the group at once), and
the hook waits until that has happened. The position was saved after the last batch, so nothing is
repeated next time.

## 8. Common mistakes

| Symptom | Cause | Fix |
|---|---|---|
| `NOT stored ... not present in metadata` | Wrong topic name, or the broker is not reachable | Check `kafka-topics.sh --list` and that the broker is up |
| Consumer prints nothing and ends | The group already saved its position at the end | Use a new group name, or check the lag |
| Same records read again and again | Position never saved (`--no-commit`, or a crash before the commit) | Commit after the work; make the work safe to repeat |
| Program ends but the last records are missing | `send` was never given time to finish | Close the producer (or flush) before exiting, and check the callback |
| `Connection refused` / timeouts from your computer | Using the Docker-internal address `kafka:9092` outside Docker | Use `localhost:9094` (the default here) |
| Exit code 0 but nothing arrived | The result of `send` was ignored | Always handle the callback |

## 9. Check yourself

1. Why does `send` return before the record is stored? What tells you it was stored?
2. What is the difference between committing before and after the work?
3. A consumer crashes after doing the work for record 7 but before committing. What happens on restart?
4. Why does `RecordLoop.stop()` call `wakeup()` instead of just setting a flag?
5. **Exercise:** change the handler in `LabClients` so that `order-3` is rejected as well, rebuild,
   run `consume orders g4 6`, and predict the output first.

<details><summary>Answers</summary>

1. The client sends in batches in the background, which is much faster than one request per record.
   The callback with no error says the broker stored it.
2. Before: a crash can lose records (at most once). After: a crash can repeat records (at least once).
3. The group's saved position is before record 7, so record 7 is read and processed again.
4. A flag is only seen when `poll` returns, and `poll` may be waiting. `wakeup()` interrupts that wait.
5. `handled=4 skipped=2`: `order-3` (offset 2) and `poison` (offset 5) are both skipped, each with
   its own `WARN` line.

</details>

## Words introduced

Callback, commit, at-least-once, at-most-once, idempotent producer, shutdown hook, advertised
listener, dead-letter topic (preview). They are in the [glossary](../GLOSSARY.md).
