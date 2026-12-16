#!/usr/bin/env bash
# Scans a container image for known vulnerabilities in its operating system packages and in the
# Java libraries inside it. Fails when a HIGH or CRITICAL problem has a fix available.
#   scripts/lab/scan-image.sh [image]      (default: kafka-lab/order-service:local)
set -euo pipefail
image=${1:-kafka-lab/order-service:local}
# The scanner is pinned by tag AND digest. In March 2026 the Trivy tags and its GitHub Action were
# replaced by malicious copies for a few hours; a digest cannot be re-pointed (see ADR-0013).
trivy='ghcr.io/aquasecurity/trivy:0.76.1@sha256:790fd66d1697395d8693d1acaa1ea702406a20f109b6fc7bac8db623eca6c06c'
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
# Give the scanner a copy of the image as a file, not access to the Docker socket.
docker save "$image" --output "$work/image.tar"
docker run --rm --volume "$work:/input:ro" "$trivy" image \
  --input /input/image.tar --skip-version-check --scanners vuln \
  --severity HIGH,CRITICAL --ignore-unfixed --exit-code 1
