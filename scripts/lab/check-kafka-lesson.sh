#!/usr/bin/env bash
# Runs the experiments of lesson 5, prints every command with its real output, and checks the
# results the lesson promises.
set -uo pipefail
out=$(mktemp)
exec > >(tee "$out") 2>&1
cd "$(dirname "$0")/../.."
compose=(docker compose -f infrastructure/compose/kafka.yml)
k=scripts/lab/kafka.sh
step() { printf '\n=== %s\n$ %s\n' "$1" "$2"; }
run() { step "$1" "${*:2}"; "${@:2}" 2>&1; echo "[exit $?]"; }
"${compose[@]}" down -v >/dev/null 2>&1
run 'start the broker' "${compose[@]}" up -d --wait
run 'status' "${compose[@]}" ps
run 'topics before' $k kafka-topics.sh --list
run 'create topic' $k kafka-topics.sh --create --topic orders --partitions 1
run 'list topics' $k kafka-topics.sh --list
run 'describe' $k kafka-topics.sh --describe --topic orders
step 'typo topic' "echo hello | kafka.sh kafka-console-producer.sh --topic ordres --command-property max.block.ms=5000"
echo hello | $k kafka-console-producer.sh --topic ordres --command-property max.block.ms=5000 2>&1 | cut -c1-230; echo "[exit ${PIPESTATUS[1]}]"
step 'produce three' "printf 'first\nsecond\nthird\n' | kafka.sh kafka-console-producer.sh --topic orders"
printf 'first\nsecond\nthird\n' | $k kafka-console-producer.sh --topic orders 2>&1; echo "[exit $?]"
run 'consume from beginning' $k kafka-console-consumer.sh --topic orders --from-beginning --max-messages 3 --timeout-ms 10000
run 'consume again' $k kafka-console-consumer.sh --topic orders --from-beginning --max-messages 3 --timeout-ms 10000
run 'consume without from-beginning' $k kafka-console-consumer.sh --topic orders --timeout-ms 8000
step 'keyed produce' "printf 'alice:paid\nbob:paid\nalice:shipped\n' | kafka.sh kafka-console-producer.sh --topic orders --reader-property parse.key=true --reader-property key.separator=:"
printf 'alice:paid\nbob:paid\nalice:shipped\n' | $k kafka-console-producer.sh --topic orders --reader-property parse.key=true --reader-property key.separator=: 2>&1; echo "[exit $?]"
run 'consume with details' $k kafka-console-consumer.sh --topic orders --from-beginning --max-messages 6 --timeout-ms 10000 --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.timestamp=false
run 'consume in a group' $k kafka-console-consumer.sh --topic orders --group readers --from-beginning --max-messages 6 --timeout-ms 10000
run 'group state' $k kafka-consumer-groups.sh --describe --group readers
step 'one more message' "echo seventh | kafka.sh kafka-console-producer.sh --topic orders"
echo seventh | $k kafka-console-producer.sh --topic orders 2>&1; echo "[exit $?]"
run 'group lag' $k kafka-consumer-groups.sh --describe --group readers
run 'files on disk' "${compose[@]}" exec -T kafka ls -l /var/lib/kafka/data/orders-0
run 'dump a segment' "${compose[@]}" exec -T kafka /opt/kafka/bin/kafka-dump-log.sh --print-data-log --files /var/lib/kafka/data/orders-0/00000000000000000000.log
run 'restart' "${compose[@]}" restart kafka
run 'wait healthy' "${compose[@]}" up -d --wait
run 'after restart' $k kafka-console-consumer.sh --topic orders --from-beginning --max-messages 6 --timeout-ms 10000
run 'stop and keep data' "${compose[@]}" down
run 'start again' "${compose[@]}" up -d --wait
run 'data survived' $k kafka-topics.sh --list
run 'stop and delete data' "${compose[@]}" down -v
run 'start again' "${compose[@]}" up -d --wait
run 'data gone' $k kafka-topics.sh --list
"${compose[@]}" logs kafka 2>&1 | tail -5
"${compose[@]}" down -v >/dev/null 2>&1

sleep 1
fail=0
expect() { grep -qF -- "$1" "$out" || { echo "LESSON CHECK FAILED: missing: $1" >&2; fail=1; }; }
expect 'Created topic orders.'
expect 'Topic: orders'
expect 'Leader: 1'
expect 'UNKNOWN_TOPIC_OR_PARTITION'
expect 'Topic ordres not present in metadata after 5000 ms.'
expect 'Processed a total of 3 messages'
expect 'Processed a total of 0 messages'
expect 'Offset:3	alice	paid'
expect 'Offset:5	alice	shipped'
expect 'readers         orders          0          6               6               0'
expect '00000000000000000000.log'
expect 'payload: first'
expect 'readers         orders          0          6               7               1'
expect '__consumer_offsets'
[[ $(grep -c -x 'orders' "$out") -ge 2 ]] || { echo 'LESSON CHECK FAILED: topic did not survive down' >&2; fail=1; }
exit $fail
