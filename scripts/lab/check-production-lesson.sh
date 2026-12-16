#!/usr/bin/env bash
# Runs the experiments of lesson 9, prints every command with its real output, and checks the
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
  "${compose[@]}" --profile app down -v >/dev/null 2>&1
}
trap cleanup EXIT
get() { curl -s -w '\n[http %{http_code}]\n' "localhost:8081$1"; }
post() { curl -s -H 'Content-Type: application/json' -d "$1" localhost:8081/orders; echo; }
wait_up() { for _ in $(seq 1 60); do curl -sf localhost:8081/actuator/health/liveness >/dev/null && return; sleep 1; done; echo 'TIMEOUT waiting for the application'; }

"${compose[@]}" --profile app down -v >/dev/null 2>&1
run 'start the broker' "${compose[@]}" up -d --wait

step 'start the application' "java -jar $jar &"
java -jar "$jar" >"$app_log" 2>&1 &
app_pid=$!
wait_up
step 'health' 'curl localhost:8081/actuator/health'
get /actuator/health | python3 -m json.tool 2>/dev/null || get /actuator/health
step 'liveness and readiness' 'curl .../health/liveness  .../health/readiness'
get /actuator/health/liveness
get /actuator/health/readiness

step 'Kafka stops' 'docker compose stop kafka'
"${compose[@]}" stop kafka >/dev/null 2>&1
sleep 3
get /actuator/health/liveness
get /actuator/health/readiness
get /actuator/health | python3 -c 'import sys,json; t=sys.stdin.read().rsplit("\n[http",1)[0]; d=json.loads(t); print(d["status"], d["components"]["kafka"])'
step 'Kafka starts again' 'docker compose start kafka'
"${compose[@]}" start kafka >/dev/null 2>&1
for _ in $(seq 1 30); do
  curl -s localhost:8081/actuator/health/readiness | grep -q '"UP"' && break; sleep 2
done
get /actuator/health/readiness

step 'metrics' 'three orders, then the counters'
for c in alice bob carol; do post "{\"customer\":\"$c\",\"item\":\"book\"}" >/dev/null; done
get /actuator/metrics/orders.stored
step 'prometheus text' 'curl .../actuator/prometheus | grep orders_'
curl -s localhost:8081/actuator/prometheus | grep -E '^(# TYPE )?orders_'
step 'kafka client numbers' 'curl .../actuator/prometheus | grep kafka_producer_record_send_total'
curl -s localhost:8081/actuator/prometheus | grep -E '^kafka_producer_record_send_total' | cut -c1-160 | head -3
step 'available metrics, first lines' 'curl .../actuator/metrics'
curl -s localhost:8081/actuator/metrics | python3 -c 'import sys,json; n=json.load(sys.stdin)["names"]; print(len(n), "metrics, for example:", n[:6])'

step 'stop the application' 'kill -TERM'
kill -TERM "$app_pid"; wait "$app_pid"; app_pid=
step 'start with JSON logs' "SPRING_PROFILES_ACTIVE=json java -jar $jar &"
SPRING_PROFILES_ACTIVE=json java -jar "$jar" >"$app_log" 2>&1 &
app_pid=$!
wait_up
post '{"customer":"alice","item":"book"}' >/dev/null
for _ in $(seq 1 30); do grep -q 'processed order' "$app_log" && break; sleep 1; done
step 'one JSON log line' 'grep "processed order" log | python3 -m json.tool'
grep 'processed order' "$app_log" | head -1 | python3 -m json.tool
kill -TERM "$app_pid"; wait "$app_pid"; app_pid=

step 'build the image' 'docker compose --profile app build order-service'
"${compose[@]}" --profile app build order-service 2>&1 | tail -3
run 'start it as a container' "${compose[@]}" --profile app up -d --wait order-service
wait_up
post '{"customer":"alice","item":"book"}'
run 'who runs it' "${compose[@]}" exec -T order-service id
run 'can it write to its files?' "${compose[@]}" exec -T order-service touch /app/new-file
run 'can it write to /tmp?' "${compose[@]}" exec -T order-service touch /tmp/new-file
run 'image size and user' docker image inspect kafka-lab/order-service:local --format 'size={{.Size}} user={{.Config.User}}'
step 'scan the image' 'scripts/lab/scan-image.sh'
scripts/lab/scan-image.sh 2>&1 | grep -vE '^$' | cut -c1-200; echo "scan exit code: ${PIPESTATUS[0]}"
sleep 1
fail=0
expect() { grep -qF -- "$1" "$out" || { echo "LESSON CHECK FAILED: missing: $1" >&2; fail=1; }; }
expect '"status":"UP"'
expect '"status":"DOWN"'
expect 'Read-only file system'
expect 'uid=10001'
expect 'user=10001'
expect "scan exit code: 0"
expect 'orders_stored_total'
expect '"logger": "io.github.ru5iru.kafkalab.springkafka.OrderListener"'
if grep -q TIMEOUT "$out"; then echo 'LESSON CHECK FAILED: application did not start' >&2; fail=1; fi
exit $fail
