# Partitions, keys and consumer groups

- **Before this:** [lesson 6](06-java-clients.md) (the Java clients, and a running broker)
- **Afterwards you can:** predict which partition a record goes to and which consumer reads it, and
  explain why ordering and scaling work the way they do
- **Plan task:** 9

## 1. What is it?

Until now every topic had one partition. A real topic has several. This lesson answers one question:
**why did this consumer get this message?** There are two steps, and each has its own rule:

1. **Record to partition.** The producer picks the partition from the record's **key**.
2. **Partition to consumer.** Inside a **consumer group**, the group gives each partition to exactly
   one of its consumers.

## 2. Why do we need it?

One partition is one ordered log read by one consumer at a time. That caps throughput at what one
consumer can handle. Partitions split a topic so that many consumers can work in parallel. The cost
is that order is only kept **inside one partition**, so the key matters: records that must stay in
order (all events of one customer, say) must share a key.

## 3. How does it work?

```mermaid
flowchart LR
  P[Producer] -->|key alice| P0[Partition 0]
  P -->|key bob| P0
  P -->|key carol| P2[Partition 2]
  P1[Partition 1]
  P0 -->|owned by| A[Consumer A]
  P1 -->|owned by| B[Consumer B]
  P2 -->|owned by| C[Consumer C]
```

- **Key to partition.** With a key, the producer computes a hash of it and takes the remainder when
  divided by the number of partitions (Kafka uses the murmur2 hash). The same key always gives the same
  partition, as long as the number of partitions stays the same. Without a key, records are spread
  over the partitions.
- **Partition to consumer.** The members of a group divide the partitions among them. A partition has
  one owner in the group, so one consumer reads its records in order. When a consumer joins or
  leaves, the group **rebalances**: the partitions are divided again.
- Different groups are independent. Each has its own positions, so two groups both read everything.

## 4. Where does it fit in this project?

The order service will use the order or customer id as the key, so all events of one order stay in
order. Several instances of a service will form one group to share the work (tasks 10 and 11).

## 5. How is it built here?

No new code. You use the broker from lesson 5, the console tools, and the Java clients from lesson 6.
Our Java producer sends keys `alice`, `bob`, `carol`, so it behaves exactly like the console
producer with keys.

## 6. What happens behind the scenes?

- The offsets are **per partition**: partition 0 and partition 2 both have an offset 0. A record is
  identified by topic, partition and offset together.
- Rebalancing is coordinated by a broker, the **group coordinator**. Members send heartbeats; a member
  that goes quiet, or says it is leaving, is removed and its partitions are handed out again.
- The number of partitions is a ceiling for parallelism. A fifth consumer in a group on four
  partitions has nothing to do.

## 7. Try it

Requirements: the broker from lesson 5 and the build from lesson 6. `JAR` means
`applications/kafka-clients/target/kafka-clients-lab-0.1.0-SNAPSHOT.jar`. Outputs come from a real
run. Start from an empty broker: `docker compose -f infrastructure/compose/kafka.yml down -v`, then
`up -d --wait`.

### Activity 1: a topic with three partitions

**Do:**

```bash
scripts/lab/kafka.sh kafka-topics.sh --create --topic events --partitions 3
scripts/lab/kafka.sh kafka-topics.sh --describe --topic events
```

**Expect** `PartitionCount: 3` and three lines, `Partition: 0`, `1` and `2`, each with `Leader: 1`.

**Why:** one broker leads all three partitions. On a cluster, leaders are spread over the brokers.

### Activity 2: where do keys go?

**Guess first:** nine records with three keys. Which partitions will be used, and how many records
will each get?

**Do:**

```bash
printf 'alice:1\nbob:1\ncarol:1\nalice:2\nbob:2\ncarol:2\nalice:3\nbob:3\ncarol:3\n' | scripts/lab/kafka.sh kafka-console-producer.sh --topic events --reader-property parse.key=true --reader-property key.separator=:
scripts/lab/kafka.sh kafka-console-consumer.sh --topic events --from-beginning --max-messages 9 --timeout-ms 10000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.timestamp=false | sort
```

**Expect:**

```text
Partition:0	Offset:0	alice	1
Partition:0	Offset:1	bob	1
Partition:0	Offset:2	alice	2
Partition:0	Offset:3	bob	2
Partition:0	Offset:4	alice	3
Partition:0	Offset:5	bob	3
Partition:2	Offset:0	carol	1
Partition:2	Offset:1	carol	2
Partition:2	Offset:2	carol	3
```

**Why:** `alice` and `bob` happen to hash to partition 0 and `carol` to partition 2. Nothing went to
partition 1. Three keys cannot spread evenly over three partitions, and a hash does not promise
that each partition gets a key. Inside each key the values are in order (1, 2, 3).

The `| sort` is there because the console consumer prints partition by partition, and the order
between partitions is not defined. **Kafka orders records only inside a partition.**

### Activity 3: the Java producer follows the same rule

**Do:**

```bash
bash scripts/wsl/lab.sh java -jar JAR produce events 6
```

**Expect:**

```text
INFO OrderProducer - stored events-0 offset 6 key=bob
INFO OrderProducer - stored events-0 offset 7 key=alice
INFO OrderProducer - stored events-0 offset 8 key=bob
INFO OrderProducer - stored events-0 offset 9 key=alice
INFO OrderProducer - stored events-2 offset 3 key=carol
INFO OrderProducer - stored events-2 offset 4 key=carol
INFO LabClients - acknowledged=6 failed=0
```

**Why:** the same keys land in the same partitions, and the offsets continue where Activity 2 stopped
(6 in partition 0, 3 in partition 2). The rule belongs to Kafka's client library, not to one tool.

### Activity 4: a group shares the partitions

You need four terminals. In terminal 1:

```bash
bash scripts/wsl/lab.sh java -jar JAR consume events team 100000 --idle-seconds 600
```

(`team` is the group name; the large numbers keep it running.) In terminal 4 check the members:

```bash
scripts/lab/kafka.sh kafka-consumer-groups.sh --describe --group team --members
```

**Expect** one member, with `#PARTITIONS` equal to `3`. Then start the same command in terminal 2 and
describe again, then in terminal 3 and describe again.

**Expect** the `#PARTITIONS` column to read `2` and `1`, and then `1`, `1` and `1`. (Which member holds
which number can change from run to run, and the group needs a few seconds to settle.)

**Why:** each time a consumer joined, the group rebalanced and the three partitions were divided
again. With three members each has one.

**Do:**

```bash
scripts/lab/kafka.sh kafka-consumer-groups.sh --describe --group team
```

**Expect** three lines, one per partition, each with a different `CONSUMER-ID` (a name that starts
with `lab-consumer-`). For example:

```text
team events 0 10 10 0 lab-consumer-<id>
team events 1 0 0 0 lab-consumer-<id>
team events 2 5 5 0 lab-consumer-<id>
```

(Columns shown: group, topic, partition, current offset, log end offset, lag, consumer.)

**Why:** this is the answer to "which consumer gets which message". A record goes to the owner of its
partition. Partition 1 is empty, so whoever owns it has nothing to do.

### Activity 5: watch each consumer's share

**Do:** in terminal 4, send nine more records:

```bash
bash scripts/wsl/lab.sh java -jar JAR produce events 9
```

Then look at the three consumer terminals.

**Expect** one consumer printing six `read events-0 ...` lines, one printing three `read events-2 ...`
lines, and one printing nothing. In our run the three consumers read: 0, 6 and 3 new records.

**Why:** `bob` and `alice` (6 of the 9 records) go to partition 0, `carol` (3) to partition 2. Each
partition has one owner, so the work is split by partition, not by record. A skewed set of keys makes
a skewed workload.

### Activity 6: more consumers than partitions, and a consumer that leaves

**Do:** start a fourth consumer in a new terminal and describe the members.

**Expect** `#PARTITIONS` values of `1`, `1`, `1` and `0`.

**Why:** there are only three partitions, so the fourth consumer is idle. It is useful as a spare: if
another consumer leaves, it takes over.

**Do:** stop one of the consumers with **Ctrl+C**, wait a few seconds and describe again.

**Expect** `1`, `1`, `1`: the partitions of the one that left were handed out again.

### Activity 7: adding partitions moves keys

**Guess first:** you grow a topic from 3 to 6 partitions. Do the keys stay where they were?

**Do:**

```bash
scripts/lab/kafka.sh kafka-topics.sh --create --topic grow --partitions 3
for key in k1 k2 k3 k4 k5 k6; do echo "$key:before"; done | scripts/lab/kafka.sh kafka-console-producer.sh --topic grow --reader-property parse.key=true --reader-property key.separator=:
scripts/lab/kafka.sh kafka-topics.sh --alter --topic grow --partitions 6
for key in k1 k2 k3 k4 k5 k6; do echo "$key:after"; done | scripts/lab/kafka.sh kafka-console-producer.sh --topic grow --reader-property parse.key=true --reader-property key.separator=:
scripts/lab/kafka.sh kafka-console-consumer.sh --topic grow --from-beginning --max-messages 12 --timeout-ms 10000 --formatter-property print.partition=true --formatter-property print.key=true --formatter-property print.timestamp=false | sort -k2,2 -k3,3
```

**Expect:**

```text
Partition:5	k1	after
Partition:2	k1	before
Partition:3	k2	after
Partition:0	k2	before
Partition:4	k3	after
Partition:1	k3	before
Partition:4	k4	after
Partition:1	k4	before
Partition:0	k5	after
Partition:0	k5	before
Partition:1	k6	after
Partition:1	k6	before
```

**Why:** the partition is the hash modulo the **number of partitions**, so changing the number changes
the answer for many keys. Four of the six keys moved (k1, k2, k3, k4); k5 and k6 stayed. Records of
`k1` are now in two partitions, and their order across the two is no longer guaranteed. Kafka lets you
add partitions but not remove them, so choose the number with care. Plan for growth early.

## 8. Common mistakes

| Symptom | Cause | Fix |
|---|---|---|
| Records of one customer arrive out of order | No key, or different keys per record | Use the same key for records that must stay in order |
| One partition much busier than the rest | Few keys, or one very common key | Use a key with many different values |
| Extra consumers do nothing | More consumers than partitions | Add partitions, or run fewer consumers |
| Key order breaks after adding partitions | The hash now divides by a new number | Decide the partition count early; migrate with care |
| A consumer receives nothing right after starting | The group is still rebalancing | Wait a few seconds and describe the group |
| Two services share one group name and steal each other's records | Same `group.id` | One group per service |

## 9. Check yourself

1. What are the two rules that decide which consumer reads a record?
2. Why is `sort` needed in Activity 2? What would you see without it?
3. A topic has 4 partitions and one group has 6 consumers. How many are busy?
4. Why do records of key `k1` lose their order guarantee after you add partitions?
5. **Exercise:** make a topic `pay` with 2 partitions and send 6 records with the keys `a`, `b`, `c`.
   Predict the partitions first, then check. Do any two keys share a partition?

<details><summary>Answers</summary>

1. The key decides the partition (hash modulo partition count); the group decides the owner of each partition.
2. Records are read partition by partition and the order across partitions is not defined. Without `sort` the lines may appear grouped differently from run to run.
3. Four. Two consumers are idle.
4. Old records stay in the old partition and new ones may go to a new one, and order is only kept inside one partition.
5. With 3 keys and 2 partitions, at least two keys must share a partition (pigeonhole). The exact assignment is deterministic, so run it twice and you get the same answer.

</details>

## Words introduced

Partition, key, rebalance, group coordinator, skew. They are in the [glossary](../GLOSSARY.md).
