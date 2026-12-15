# Your first Kafka message

- **Before this:** [lesson 4](04-git-and-pull-requests.md). You do not need Java for this lesson.
- **Afterwards you can:** start a Kafka broker, create a topic, send and read messages, and explain
  where a message lives after you send it
- **Plan task:** 7

## 1. What is it?

**Apache Kafka** is a program that stores a long list of messages and lets other programs add to it
and read from it. The server is called a **broker**. A **topic** is a named list, such as `orders`.
A message in Kafka is called a **record**. A **producer** writes records and a **consumer** reads them.

In this lesson you run one broker in a container and use Kafka's own command-line tools as the
producer and consumer.

## 2. Why do we need it?

Picture an online shop. When an order is placed, billing, delivery and email must all hear about it.
If the order service calls each of them directly, it must know all of them, and it fails when one is
down.

With Kafka the order service writes one record to `orders` and stops caring. Each of the others reads
the topic at its own speed, now or an hour later. The records stay, so a service that was down can
catch up. That is the idea behind everything that follows in this project.

## 3. How does it work?

```mermaid
flowchart LR
  P[Producer] -->|1. send record| B[Broker]
  B -->|2. append to the end of the partition log| D[(Files on disk)]
  B -->|3. acknowledge| P
  C[Consumer] -->|4. fetch from an offset| B
```

1. The producer sends a record to a topic.
2. The broker **appends** it to the end of a file called the **log**. Records are never edited in place.
3. The broker confirms. This confirmation is the **acknowledgement**.
4. A consumer asks for records starting at an **offset**, the position number of a record. Reading
   does not remove anything.

A topic is split into **partitions**. Each partition is its own ordered log with its own offsets.
This lesson uses one partition; [task 9](../roadmap/PLAN.md) shows why there can be more.

## 4. Where does it fit in this project?

Every later task uses this broker. Task 8 writes Java programs that talk to it. Task 10 does the same
through Spring. The broker is defined in `infrastructure/compose/kafka.yml`.

## 5. How is it built here?

**Docker Compose** starts containers from a file. Our file starts one container, the Apache Kafka
image `apache/kafka:4.4.0`. The lines that matter:

```yaml
KAFKA_PROCESS_ROLES: broker,controller   # this one node does both jobs
KAFKA_LOG_DIRS: /var/lib/kafka/data      # where records are stored...
volumes:
  - kafka-data:/var/lib/kafka/data       # ...and that folder is kept in a volume
KAFKA_AUTO_CREATE_TOPICS_ENABLE: "false" # a typo in a topic name must fail
```

- **KRaft** is Kafka's own way of keeping its metadata (which topics exist, who leads). Older
  versions needed a separate program, ZooKeeper. We use KRaft, so there is nothing else to run.
- A **volume** is storage that Docker keeps outside the container. Without one, removing the
  container would remove the records.
- Only one broker exists, so every "number of copies" setting is 1. A real cluster uses 3 or more.

`scripts/lab/kafka.sh` is a small helper. It runs a Kafka tool inside the container and adds the
broker address for you: `scripts/lab/kafka.sh kafka-topics.sh --list`.

## 6. What happens behind the scenes?

Activity 5 shows the files. In short: the broker writes each batch of records to a **segment file**
(`.log`), plus two index files that let it find an offset quickly. Consumers do not delete anything.
Records leave only when a retention rule (by default seven days) removes old segments.

A consumer that belongs to a **consumer group** has its position saved in an internal topic called
`__consumer_offsets`. That is how it continues where it stopped.

## 7. Try it

Requirements: Docker works in your terminal ([setup step 7](../SETUP.md)). Run the commands from the
repository root. Output below comes from a real run on Ubuntu; ids, times and file dates will differ
on your computer.

### Activity 1: start the broker

**Do:**

```bash
docker compose -f infrastructure/compose/kafka.yml up -d --wait
docker compose -f infrastructure/compose/kafka.yml ps
```

**Expect** the first command to end with `Container kafka-lab-broker  Healthy`. The first run also
downloads the image, which takes a minute. The second shows `Up ... (healthy)`.

**Why:** `up -d` starts the container in the background. `--wait` returns only when the health check
passes. The check asks the broker for its supported API versions, so "healthy" means it really
answers, not just that the process exists.

### Activity 2: create a topic and look at it

**Do:**

```bash
scripts/lab/kafka.sh kafka-topics.sh --list
scripts/lab/kafka.sh kafka-topics.sh --create --topic orders --partitions 1
scripts/lab/kafka.sh kafka-topics.sh --describe --topic orders
```

**Expect** an empty list, then `Created topic orders.`, then:

```text
Topic: orders	TopicId: BQ7v5uHOSVeY0o7oK5A2rA	PartitionCount: 1	ReplicationFactor: 1	Configs: min.insync.replicas=1
	Topic: orders	Partition: 0	Leader: 1	Replicas: 1	Isr: 1	Elr: 	LastKnownElr:
```

**Why:** the first list is empty because nothing exists yet. In the description, `Leader: 1` means
broker number 1 (`KAFKA_NODE_ID`) handles this partition. `Replicas: 1` and `Isr: 1` mean one copy
exists and it is in sync. With three brokers you would see three numbers.

### Activity 3: send a message to a topic that does not exist

**Guess first:** does Kafka create the missing topic, or fail?

**Do:**

```bash
echo hello | scripts/lab/kafka.sh kafka-console-producer.sh --topic ordres --command-property max.block.ms=5000
```

**Expect** about eight lines like this, then an error after five seconds:

```text
WARN [Producer clientId=console-producer] The metadata response from the cluster reported a recoverable issue with correlation id 1 : {ordres=UNKNOWN_TOPIC_OR_PARTITION}
ERROR Error when sending message to topic ordres with key: null, value: 5 bytes with error:
org.apache.kafka.common.errors.TimeoutException: Topic ordres not present in metadata after 5000 ms.
```

**Why:** `ordres` is a typo. Our file turned automatic topic creation off, so the broker answers
`UNKNOWN_TOPIC_OR_PARTITION` and the producer retries until `max.block.ms` (the longest it may wait)
runs out. With the default setting Kafka would silently create `ordres`, and your records would go to
a topic nobody reads.

Notice also that the command **exits with code 0**, as if it worked, although the message was not
sent. Remember this: "the command finished" does not mean "the message arrived". Task 8 returns to it.

### Activity 4: send and read messages

**Do:**

```bash
printf 'first\nsecond\nthird\n' | scripts/lab/kafka.sh kafka-console-producer.sh --topic orders
scripts/lab/kafka.sh kafka-console-consumer.sh --topic orders --from-beginning --max-messages 3 --timeout-ms 10000
```

**Expect** the producer to print nothing. The consumer prints a one-line notice about a new consumer
protocol, then:

```text
first
second
third
Processed a total of 3 messages
```

**Why:** each input line became one record. `--from-beginning` starts at offset 0.
`--max-messages 3` stops after three records.

Now run the same consumer command again.

**Expect** the same three records.

**Why:** reading does not remove records. Many consumers can read the same data independently. This
is the main difference from a queue that hands each item to one reader.

Now run the consumer once more **without** `--from-beginning`:

```bash
scripts/lab/kafka.sh kafka-console-consumer.sh --topic orders --timeout-ms 8000
```

**Expect** `Processed a total of 0 messages`, preceded by a `TimeoutException` error line.

**Why:** with no saved position and no `--from-beginning`, a consumer starts at the **end** and
waits for new records. None arrived within eight seconds, so it gave up. The error text is noisy but
it is only the timeout we asked for.

### Activity 5: look at the offsets and the files

**Do:**

```bash
printf 'alice:paid\nbob:paid\nalice:shipped\n' | scripts/lab/kafka.sh kafka-console-producer.sh --topic orders --reader-property parse.key=true --reader-property key.separator=:
scripts/lab/kafka.sh kafka-console-consumer.sh --topic orders --from-beginning --max-messages 6 --timeout-ms 10000 --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.timestamp=false
```

**Expect:**

```text
Offset:0	null	first
Offset:1	null	second
Offset:2	null	third
Offset:3	alice	paid
Offset:4	bob	paid
Offset:5	alice	shipped
```

**Why:** the offsets continue from 3, because the new records were appended after the old ones. The
first three have no **key** (`null`). A key is an optional label on a record; task 9 shows how it
chooses the partition.

**Do:** look inside the broker:

```bash
docker compose -f infrastructure/compose/kafka.yml exec kafka ls -l /var/lib/kafka/data/orders-0
docker compose -f infrastructure/compose/kafka.yml exec kafka /opt/kafka/bin/kafka-dump-log.sh --print-data-log --files /var/lib/kafka/data/orders-0/00000000000000000000.log
```

**Expect** the folder to hold `00000000000000000000.log`, `.index`, `.timeindex`,
`leader-epoch-checkpoint` and `partition.metadata`. The dump ends with lines like:

```text
| offset: 3 CreateTime: 1797325727660 keySize: 5 valueSize: 4 sequence: 0 headerKeys: [] key: alice payload: paid
| offset: 5 CreateTime: 1797325727668 keySize: 5 valueSize: 7 sequence: 2 headerKeys: [] key: alice payload: shipped
```

**Why:** the folder name is `<topic>-<partition>`. The `.log` file holds your records, and the file
name is the offset of its first record. You also see that the first three records arrived as one
**batch** (`baseOffset: 0 lastOffset: 2 count: 3`) and the next three as another: the producer sends
records in batches.

### Activity 6: groups and lag

**Do:**

```bash
scripts/lab/kafka.sh kafka-console-consumer.sh --topic orders --group readers --from-beginning --max-messages 6 --timeout-ms 10000
scripts/lab/kafka.sh kafka-consumer-groups.sh --describe --group readers
```

**Expect:**

```text
GROUP           TOPIC           PARTITION  CURRENT-OFFSET  LOG-END-OFFSET  LAG
readers         orders          0          6               6               0
```

(and the message `Consumer group 'readers' has no active members.`)

**Why:** a consumer with `--group` has its position saved. `CURRENT-OFFSET` is the next offset the
group will read, `LOG-END-OFFSET` is the end of the log, and **lag** is the difference: how far
behind the group is. Zero means caught up. Lag is the number operators watch.

**Try:** send one more message, then describe the group again.

**Expect** `CURRENT-OFFSET 6`, `LOG-END-OFFSET 7` and `LAG 1`. The group has not read the new record yet.

### Activity 7: what survives?

**Do:**

```bash
docker compose -f infrastructure/compose/kafka.yml down
docker compose -f infrastructure/compose/kafka.yml up -d --wait
scripts/lab/kafka.sh kafka-topics.sh --list
```

**Expect** `__consumer_offsets` and `orders`.

**Why:** `down` removes the container but not the volume, so the records and topics are still there.

**Do:**

```bash
docker compose -f infrastructure/compose/kafka.yml down -v
docker compose -f infrastructure/compose/kafka.yml up -d --wait
scripts/lab/kafka.sh kafka-topics.sh --list
```

**Expect** an empty list.

**Why:** `-v` also removes the volumes. This is how you reset the lab to nothing. Use it whenever
an experiment leaves the broker in a state you do not understand.

## 8. Common mistakes

| Symptom | Cause | Fix |
|---|---|---|
| `docker: command not found` or no `compose` | Docker is not installed in WSL | Run setup step 7 |
| `Cannot connect to the Docker daemon` | Docker is not running | `sudo systemctl start docker` |
| The consumer prints nothing | You forgot `--from-beginning`, or the topic is empty | Add `--from-beginning`; check the topic name |
| `UNKNOWN_TOPIC_OR_PARTITION` | The topic does not exist, usually a typo | `kafka-topics.sh --list`, then create it |
| Topic gone after a restart | You used `down -v` | Use `down` to keep data |
| Port or name conflict on start | An older broker container still runs | `docker compose -f infrastructure/compose/kafka.yml down` |

## 9. Check yourself

1. Why can two consumers read the same record?
2. What does lag 0 mean?
3. Why does a consumer without `--from-beginning` and without a saved position see nothing?
4. The producer command exited with code 0 but the topic does not have your message. What happened?
5. **Exercise:** create a topic `payments`, send two records and read them back with their offsets.

<details><summary>Answers</summary>

1. Reading does not remove records; each consumer keeps its own position.
2. The group has read everything up to the end of the log.
3. It starts at the end of the log and only sees records that arrive later.
4. The send failed (for example, unknown topic) but the console tool does not report that through its
   exit code. A real application must check the result of each send.
5. `scripts/lab/kafka.sh kafka-topics.sh --create --topic payments --partitions 1`, then produce two
   lines and consume with `--from-beginning --formatter-property print.offset=true`. Expect offsets 0 and 1.

</details>

## Words introduced

Broker, topic, record, partition, offset, producer, consumer, consumer group, lag, KRaft, volume,
Docker Compose. They are in the [glossary](../GLOSSARY.md).
