#!/usr/bin/env bash
# Sends a few requests to the running starter app and prints each answer.
# Start the app first, then run: bash scripts/lab/try-app.sh
set -euo pipefail
base=${1:-http://127.0.0.1:8080}

show() {
  local title=$1
  shift
  printf '\n### %s\n' "$title"
  curl --silent --show-error --max-time 10 --write-out '\nHTTP %{http_code}\n' "$@"
}

show '1. Read the objective' "$base/api/learning-objective"
show '2. Preview a valid objective' -H 'Content-Type: application/json' \
  --data '{"objective":"Send my first Kafka message"}' "$base/api/learning-objective/preview"
show '3. Blank objective' -H 'Content-Type: application/json' \
  --data '{"objective":"   "}' "$base/api/learning-objective/preview"
show '4. Broken JSON' -H 'Content-Type: application/json' \
  --data '{bad' "$base/api/learning-objective/preview"
show '5. Wrong content type' -H 'Content-Type: text/plain' \
  --data 'hello' "$base/api/learning-objective/preview"
show '6. Wrong method' -X DELETE "$base/api/learning-objective"
show '7. Unknown address' "$base/api/nothing-here"
printf '\n'
