#!/usr/bin/env bash
# Runs the experiments of lesson 7, prints every command with its real output, and checks the
# results the lesson promises. Needs: the project built (mvnw verify) and Docker.
set -uo pipefail
cd "$(dirname "$0")/../.."
out=$(mktemp)
exec > >(tee "$out") 2>&1
compose=(docker compose -f infrastructure/compose/kafka.yml)
k=scripts/lab/kafka.sh
jar=applications/kafka-clients/target/kafka-clients-lab-0.1.0-SNAPSHOT.jar
logs=$(mktemp -d)
pids=()
step() { printf '\n=== %s\n$ %s\n' "$1" "$2"; }
run() { step "$1" "${*:2}"; "${@:2}" 2>&1; echo "[exit $?]"; }
cleanup() {
  kill "${pids[@]}" 2>/dev/null
  "${compose[@]}" down -v >/dev/null 2>&1
}
trap cleanup EXIT

# Prints how many partitions each member of group "team" has, largest first: e.g. "2 1".
counts() {
  $k kafka-consumer-groups.sh --describe --group team --members 2>/dev/null \
    | awk '$1=="team"{print $NF}' | sort -rn | paste -sd' '
}
wait_for() {
  for _ in $(seq 1 30); do
    [[ "$(counts)" == "$1" ]] && { echo "members hold partitions: $1"; return; }
    sleep 2
  done
  echo "TIMEOUT waiting for: $1 (have: $(counts))"
}
start_consumer() {
  java -jar "$jar" consume events team 100000 --idle-seconds 600 >"$logs/$1.log" 2>&1 &
  pids+=($!)
  eval "pid_$1=$!"
}

"${compose[@]}" down -v >/dev/null 2>&1
run 'start the broker' "${compose[@]}" up -d --wait
run 'create topic with 3 partitions' $k kafka-topics.sh --create --topic events --partitions 3
run 'describe' $k kafka-topics.sh --describe --topic events

step 'keyed records' "printf 'alice:1\nbob:1\ncarol:1\nalice:2\nbob:2\ncarol:2\nalice:3\nbob:3\ncarol:3\n' | kafka.sh kafka-console-producer.sh --topic events --reader-property parse.key=true --reader-property key.separator=:"
printf 'alice:1\nbob:1\ncarol:1\nalice:2\nbob:2\ncarol:2\nalice:3\nbob:3\ncarol:3\n' | $k kafka-console-producer.sh --topic events --reader-property parse.key=true --reader-property key.separator=: 2>&1
step 'read everything, sorted' "kafka.sh kafka-console-consumer.sh --topic events --from-beginning --max-messages 9 --timeout-ms 10000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.timestamp=false | sort"
$k kafka-console-consumer.sh --topic events --from-beginning --max-messages 9 --timeout-ms 10000 --formatter-property print.partition=true --formatter-property print.offset=true --formatter-property print.key=true --formatter-property print.timestamp=false 2>/dev/null | sort
run 'java producer, 6 records' java -jar "$jar" produce events 6

step 'one consumer' 'java -jar JAR consume events team ... &'
start_consumer a
wait_for '3'
step 'two consumers' 'second consumer joins'
start_consumer b
wait_for '2 1'
step 'three consumers' 'third consumer joins'
start_consumer c
wait_for '1 1 1'

step 'who owns which partition' "kafka.sh kafka-consumer-groups.sh --describe --group team | (ids hidden)"
$k kafka-consumer-groups.sh --describe --group team 2>/dev/null | awk '$1=="team"{print $1, $2, $3, $4, $5, $6, $7}' | sed -E 's/lab-consumer-[0-9a-f-]+/lab-consumer-<id>/' | sort -k3,3n
echo "distinct owners: $($k kafka-consumer-groups.sh --describe --group team 2>/dev/null | awk '$1=="team"{print $7}' | sort -u | wc -l)"

step 'new records reach one consumer per partition' 'java -jar JAR produce events 9'
before_a=$(wc -l <"$logs/a.log"); before_b=$(wc -l <"$logs/b.log"); before_c=$(wc -l <"$logs/c.log")
java -jar "$jar" produce events 9 2>&1 | tail -1
sleep 8
for c in a b c; do
  eval "before=\$before_$c"
  printf 'consumer %s read:' "$c"
  tail -n +$((before + 1)) "$logs/$c.log" | grep -o 'events-[0-9] offset' | awk '{print $1}' | sort | uniq -c | tr '\n' ' '
  echo
done

step 'four consumers' 'fourth consumer joins'
start_consumer d
wait_for '1 1 1 0'
step 'stop one consumer' 'kill -TERM consumer b'
kill -TERM "$pid_b"; wait "$pid_b" 2>/dev/null
wait_for '1 1 1'

run 'create a topic to grow' $k kafka-topics.sh --create --topic grow --partitions 3
keys='k1 k2 k3 k4 k5 k6'
step 'keys before' 'send k1..k6'
for key in $keys; do echo "$key:before"; done | $k kafka-console-producer.sh --topic grow --reader-property parse.key=true --reader-property key.separator=: 2>&1
run 'add partitions' $k kafka-topics.sh --alter --topic grow --partitions 6
step 'keys after' 'send k1..k6 again'
for key in $keys; do echo "$key:after"; done | $k kafka-console-producer.sh --topic grow --reader-property parse.key=true --reader-property key.separator=: 2>&1
step 'where did each key go' 'consume grow, sorted'
$k kafka-console-consumer.sh --topic grow --from-beginning --max-messages 12 --timeout-ms 10000 --formatter-property print.partition=true --formatter-property print.key=true --formatter-property print.timestamp=false 2>/dev/null | sort -k2,2 -k3,3

sleep 1
fail=0
expect() { grep -qF -- "$1" "$out" || { echo "LESSON CHECK FAILED: missing: $1" >&2; fail=1; }; }
expect 'PartitionCount: 3'
expect 'members hold partitions: 3'
expect 'members hold partitions: 2 1'
expect 'members hold partitions: 1 1 1'
expect 'members hold partitions: 1 1 1 0'
expect 'acknowledged=9 failed=0'
if grep -q TIMEOUT "$out"; then echo 'LESSON CHECK FAILED: a rebalance did not finish' >&2; fail=1; fi
exit $fail
