#!/usr/bin/env bash
# Run a Kafka command-line tool inside the lab broker container.
#   scripts/lab/kafka.sh kafka-topics.sh --list
# The broker address is added for you.
set -euo pipefail
[[ $# -ge 1 ]] || { echo 'Usage: kafka.sh <tool>.sh [arguments]' >&2; exit 64; }
cd "$(dirname "$0")/../.."
tool=$1
shift
tty_flag=()
[[ -t 0 ]] || tty_flag=(-T)
exec docker compose -f infrastructure/compose/kafka.yml exec "${tty_flag[@]}" kafka \
  "/opt/kafka/bin/$tool" --bootstrap-server kafka:9092 "$@"
