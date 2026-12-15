#!/usr/bin/env bash
# Runs the experiments of lesson 6, prints every command with its real output, and checks the
# results the lesson promises. Needs: the project built (mvnw verify) and Docker.
set -uo pipefail
cd "$(dirname "$0")/../.."
out=$(mktemp)
exec > >(tee "$out") 2>&1
compose=(docker compose -f infrastructure/compose/kafka.yml)
k=scripts/lab/kafka.sh
jar=applications/kafka-clients/target/kafka-clients-lab-0.1.0-SNAPSHOT.jar
clients="java -jar $jar"
step() { printf '\n=== %s\n$ %s\n' "$1" "$2"; }
run() { step "$1" "${*:2}"; "${@:2}" 2>&1; echo "[exit $?]"; }
trap '"${compose[@]}" down -v >/dev/null 2>&1' EXIT

"${compose[@]}" down -v >/dev/null 2>&1
run 'start the broker' "${compose[@]}" up -d --wait
run 'create topic' $k kafka-topics.sh --create --topic orders --partitions 1
run 'produce five' $clients produce orders 5
run 'read without saving (1)' $clients consume orders g1 5 --no-commit
run 'read without saving (2)' $clients consume orders g1 5 --no-commit
run 'read and save (1)' $clients consume orders g1 5
run 'read and save (2)' $clients consume orders g1 5
run 'group state' $k kafka-consumer-groups.sh --describe --group g1
step 'poison' "echo poison | kafka.sh kafka-console-producer.sh --topic orders"
echo poison | $k kafka-console-producer.sh --topic orders 2>&1; echo "[exit $?]"
run 'read with a bad record' $clients consume orders g2 6
run 'unknown topic' $clients produce ordres 2
run 'unreachable broker' $clients produce orders 1 --bad-broker
step 'clean shutdown' "$clients consume orders g3 1000 --idle-seconds 600 &  ...then: kill -TERM"
java -jar "$jar" consume orders g3 1000 --idle-seconds 600 > /tmp/shutdown.log 2>&1 &
pid=$!
sleep 12
kill -TERM "$pid"
wait "$pid"; echo "[exit $?]"
cat /tmp/shutdown.log
run 'group g3 afterwards' $k kafka-consumer-groups.sh --describe --group g3

sleep 1
fail=0
expect() { grep -qF -- "$1" "$out" || { echo "LESSON CHECK FAILED: missing: $1" >&2; fail=1; }; }
expect 'acknowledged=5 failed=0'
expect 'handled=5 skipped=0'
expect 'handled=0 skipped=0'
expect 'skipped orders-0 offset 5: value is poison'
expect 'NOT stored'
expect 'acknowledged=0 failed=2'
expect 'shutdown signal received'
expect 'consumer closed'
exit $fail
