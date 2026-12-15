#!/usr/bin/env bash
# Checks that the activities in lessons 2 and 3 still give the results written there.
set -euo pipefail
root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." && pwd)
cd -- "$root"
work=$(mktemp -d /tmp/kafka-lab-build.XXXXXXXX)
trap 'rm -rf -- "$work"' EXIT
expect() { grep -qF -- "$1" "$2" || { printf 'MISSING: %s\n' "$1"; cat "$2"; exit 1; }; }

printf '\n### Java exercises\n'
for file in exercises/java/*.java; do
  name=$(basename "$file" .java)
  java "$file" >"$work/$name.txt"
  diff -u "exercises/java/expected/$name.txt" "$work/$name.txt"
  echo "PASS: $name"
done

# A copy of the project, so the checkout is never edited.
mkdir "$work/copy"
tar --exclude=.git -cf - . | tar -xf - -C "$work/copy"
cd -- "$work/copy"

printf '\n### Build output\n'
sh mvnw -q clean verify >"$work/build.log" 2>&1 || { cat "$work/build.log"; exit 1; }
ls applications/lab-starter/target | grep 'jar' | tee "$work/jars"
expect 'lab-starter-0.1.0-SNAPSHOT.jar.original' "$work/jars"

printf '\n### Dependency tree\n'
sh mvnw -pl applications/lab-starter dependency:tree >"$work/tree.log" 2>&1 || { cat "$work/tree.log"; exit 1; }
grep -E '[+\\]- org\.springframework\.boot:spring-boot-starter' "$work/tree.log" | tee "$work/starters"
expect 'spring-boot-starter-webmvc:jar:4.2.0:compile' "$work/starters"
expect 'spring-boot-starter-webmvc-test:jar:4.2.0:test' "$work/starters"

printf '\n### One test class\n'
sh mvnw test -pl applications/lab-starter -Dtest=LearningObjectiveControllerTest >"$work/one.log" 2>&1 || { cat "$work/one.log"; exit 1; }
grep -E 'Tests run: [0-9]+, Failures: 0, Errors: 0, Skipped: 0$|BUILD SUCCESS' "$work/one.log" | tee "$work/one"
expect 'Tests run: 13, Failures: 0, Errors: 0, Skipped: 0' "$work/one"

printf '\n### Break the layout, then repair it\n'
source_file=applications/lab-starter/src/main/java/io/github/ru5iru/kafkalab/starter/LabStarterApplication.java
sed -i 's/^    public static void main/            public static void main/' "$source_file"
if sh mvnw validate >"$work/layout.log" 2>&1; then
  echo 'The layout check passed but should have failed.'
  exit 1
fi
expect 'format violations' "$work/layout.log"
sh mvnw -q spotless:apply >"$work/apply.log" 2>&1 || { cat "$work/apply.log"; exit 1; }
sh mvnw -q validate >"$work/again.log" 2>&1 || { cat "$work/again.log"; exit 1; }
echo 'PASS: every build activity behaved as the lessons describe'
