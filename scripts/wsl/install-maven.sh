#!/usr/bin/env bash
set -euo pipefail
readonly destination='/opt/kafka-lab/apache-maven-3.10.2'
# Maven Central keeps every release; dlcdn.apache.org removes a version once a newer one ships.
# Tried in this order. Maven Central sometimes answers 429 (too many requests) to shared CI
# addresses; the checksum below proves the file is genuine whichever server delivered it.
readonly urls=(
  'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.10.2/apache-maven-3.10.2-bin.tar.gz'
  'https://maven-central.storage-download.googleapis.com/maven2/org/apache/maven/apache-maven/3.10.2/apache-maven-3.10.2-bin.tar.gz'
  'https://archive.apache.org/dist/maven/maven-3/3.10.2/binaries/apache-maven-3.10.2-bin.tar.gz'
)
readonly checksum='57d2db6b37e7582119137ade544557bba741b29e62109ef81539a2bdfd6d0e641fdd5d8edb014af1816d0510deac6fac8f347433b3a1aa36316ba85aa77b8119'
[[ $(id -u) == 0 ]] || { echo 'Run this installer as root inside Ubuntu WSL.' >&2; exit 1; }
[[ $# -le 1 ]] || { echo 'Usage: install-maven.sh [local-archive]' >&2; exit 64; }
if [[ ! -d "$destination" ]]; then
  if [[ $# == 1 ]]; then
    archive=$1
    [[ -f "$archive" ]] || { echo 'Local Maven archive not found.' >&2; exit 1; }
  else
    download_dir=$(mktemp -d /tmp/kafka-lab-maven.XXXXXXXX)
    archive="$download_dir/maven.tar.gz"
    trap 'rm -f -- "$download_dir/maven.tar.gz"; rmdir -- "$download_dir"' EXIT
    downloaded=no
    for url in "${urls[@]}"; do
      if curl --fail --silent --show-error --location --retry 2 --retry-delay 10 --max-time 180 "$url" -o "$archive"; then
        downloaded=yes
        break
      fi
      echo "Download from ${url%%/maven2*} failed; trying the next server." >&2
    done
    [[ $downloaded == yes ]] || { echo 'Could not download Maven from any server.' >&2; exit 1; }
  fi
  printf '%s  %s\n' "$checksum" "$archive" | sha512sum --check --status
  install -d -m 0755 /opt/kafka-lab
  tar --extract --gzip --file "$archive" --directory /opt/kafka-lab --no-same-owner
fi
JAVA_HOME=/opt/kafka-lab/jdk-25.0.5.1 "$destination/bin/mvn" --version
