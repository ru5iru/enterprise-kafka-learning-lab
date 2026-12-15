#!/usr/bin/env bash
# Runs the experiments from docs/lessons/01-spring-app.md and fails if the app no longer behaves as
# the lesson says. Needs a built JAR. The last two experiments edit a temporary copy of the project.
set -euo pipefail
root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." && pwd)
cd -- "$root"
jar=applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
url=http://127.0.0.1:8080/api/learning-objective
work=$(mktemp -d /tmp/kafka-lab-lesson.XXXXXXXX)
app=''
stop() { [[ -z $app ]] || { kill "$app" 2>/dev/null || true; wait "$app" 2>/dev/null || true; app=''; }; }
trap 'stop; rm -rf -- "$work"' EXIT

start() {
  java -jar "$jar" "$@" >"$work/app.log" 2>&1 &
  app=$!
  curl --silent --output /dev/null --retry 30 --retry-delay 1 --retry-connrefused "$url"
}
expect() { # expect <text> <file>
  grep -qF -- "$1" "$2" || { printf 'MISSING: %s\n' "$1"; cat "$2"; exit 1; }
}
must_fail_to_start() { # must_fail_to_start <jar> [arguments]
  if timeout 60 java -jar "$@" >"$work/fail.log" 2>&1; then
    echo 'The application started but should not have.'
    exit 1
  fi
  sed -n '/APPLICATION FAILED TO START/,$p' "$work/fail.log"
}

for setting in --spring.profiles.active=local \
  '--lab.starter.learning-objective=Set from the command line' \
  --spring.profiles.active=locla; do
  printf '\n### Start with %s\n' "$setting"
  start "$setting"
  grep -F 'profile' "$work/app.log" | sed 's/^.*LabStarterApplication *: //'
  curl --silent "$url" | tee "$work/body"
  printf '\n'
  case $setting in
    *=local) expect 'Practice native Kafka client foundations in the local lab.' "$work/body" ;;
    *=locla) expect 'Learn native Kafka clients before Spring Kafka.' "$work/body" ;;
    *) expect 'Set from the command line' "$work/body" ;;
  esac
  stop
done

printf '\n### Start with a blank setting\n'
must_fail_to_start "$jar" --lab.starter.learning-objective=
expect 'APPLICATION FAILED TO START' "$work/fail.log"

printf '\n### Start a second copy on the same port\n'
start
must_fail_to_start "$jar"
expect 'Port 8080 was already in use' "$work/fail.log"
stop

# A copy of the project, so the checkout is never edited.
mkdir "$work/copy"
tar --exclude=.git --exclude=target -cf - . | tar -xf - -C "$work/copy"
cd -- "$work/copy"
source_file=applications/lab-starter/src/main/java/io/github/ru5iru/kafkalab/starter/learning/ConfiguredLearningObjective.java
cp "$source_file" "$work/original"

printf '\n### Remove @Component from ConfiguredLearningObjective\n'
sed -i -e '/^@Component$/d' -e '/^import org.springframework.stereotype.Component;$/d' "$source_file"
sh mvnw -q -f applications/lab-starter/pom.xml -DskipTests package >"$work/build.log" 2>&1 ||
  { cat "$work/build.log"; exit 1; }
must_fail_to_start "$jar"
expect 'LearningObjectiveSource' "$work/fail.log"
cp "$work/original" "$source_file"

printf '\n### Change the length limit from 160 to 10, then run the tests\n'
sed -i 's/@Size(max = 160)/@Size(max = 10)/' \
  applications/lab-starter/src/main/java/io/github/ru5iru/kafkalab/starter/http/LearningObjectiveController.java
if sh mvnw -f applications/lab-starter/pom.xml clean test >"$work/test.log" 2>&1; then
  echo 'The tests passed but should have failed.'
  exit 1
fi
grep -E 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$|^\[ERROR\] +[A-Za-z]|BUILD FAILURE' "$work/test.log"
printf '\nPASS: every experiment behaved as the lesson describes\n'
