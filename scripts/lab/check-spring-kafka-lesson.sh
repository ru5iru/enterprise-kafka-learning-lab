#!/usr/bin/env bash
# Runs the experiments of lesson 8, prints every command with its real output, and checks the
# results the lesson promises. Needs: the project built (mvnw verify) and Docker.
set -uo pipefail
cd "$(dirname "$0")/../.."
out=$(mktemp)
exec > >(tee "$out") 2>&1
compose=(docker compose -f infrastructure/compose/kafka.yml)
k=scripts/lab/kafka.sh
jar=applications/spring-kafka-lab/target/spring-kafka-lab-0.1.0-SNAPSHOT.jar
app_log=$(mktemp)
app_pid=
step() { printf '\n=== %s\n$ %s\n' "$1" "$2"; }
run() { step "$1" "${*:2}"; "${@:2}" 2>&1; echo "[exit $?]"; }
cleanup() {
  [[ -n "$app_pid" ]] && kill "$app_pid" 2>/dev/null
  "${compose[@]}" down -v >/dev/null 2>&1
}
trap cleanup EXIT
post() { curl -s -w '\n[http %{http_code}]\n' -H 'Content-Type: application/json' -d "$1" localhost:8081/orders; }
# The application's own log lines, without time, process id and thread.
applog() { grep -E "$1" "$app_log" | sed -E 's/^[^ ]+ +([A-Z]+) [0-9]+ --- .* : /\1 /' | cut -c1-200; }

"${compose[@]}" down -v >/dev/null 2>&1
run 'start the broker' "${compose[@]}" up -d --wait
run 'topics before the app' $k kafka-topics.sh --list

step 'start the application' "java -jar $jar &"
java -jar "$jar" >"$app_log" 2>&1 &
app_pid=$!
for _ in $(seq 1 60); do grep -q 'Started SpringKafkaLabApplication' "$app_log" && break; sleep 1; done
applog 'Started SpringKafkaLabApplication'
run 'topic created by Spring' $k kafka-topics.sh --describe --topic spring-orders

step 'five orders' 'curl POST /orders (alice, bob, alice, carol, alice)'
for c in alice bob alice carol alice; do post "{\"customer\":\"$c\",\"item\":\"book\"}"; done
sleep 3
step 'what the listener processed' 'curl localhost:8081/orders'
curl -s localhost:8081/orders; echo
applog 'processed order' | head -5

step 'invalid orders' 'curl POST with a blank customer, a missing item'
post '{"customer":" ","item":"book"}'
post '{"customer":"alice"}'

step 'an order that cannot be processed' 'curl POST poison, then a normal order'
post '{"customer":"poison","item":"book"}'
post '{"customer":"dave","item":"book"}'
sleep 4
applog 'Backoff|cannot be processed' | head -4
run 'group position' $k kafka-consumer-groups.sh --describe --group spring-lab

step 'Kafka down' "docker compose stop kafka; curl POST /orders"
"${compose[@]}" stop kafka >/dev/null 2>&1
time post '{"customer":"alice","item":"book"}'
applog 'ORDER_NOT_STORED' | head -2
step 'Kafka back' "docker compose start kafka; curl POST /orders until it works"
"${compose[@]}" start kafka >/dev/null 2>&1
for attempt in 1 2 3 4 5 6; do
  result=$(post '{"customer":"alice","item":"book"}')
  echo "attempt $attempt: $(echo "$result" | tail -1)"
  grep -q 'http 201' <<<"$result" && break
  sleep 5
done

for _ in $(seq 1 30); do
  [[ $(curl -s localhost:8081/orders | grep -o orderId | wc -l) -ge 7 ]] && break
  sleep 1
done
step 'stop the application' 'kill -TERM <pid>'
kill -TERM "$app_pid"; wait "$app_pid"; echo "[exit $?]"
app_pid=
applog 'Stopping|stopped|partitions revoked|Shutdown' | head -6
run 'group after stop' $k kafka-consumer-groups.sh --describe --group spring-lab

sleep 1
fail=0
expect() { grep -qF -- "$1" "$out" || { echo "LESSON CHECK FAILED: missing: $1" >&2; fail=1; }; }
expect 'PartitionCount: 3'
expect '[http 201]'
expect '[http 400]'
expect '[http 503]'
expect 'ORDER_NOT_STORED'
expect 'attempt'
expect 'exhausted'
exit $fail
