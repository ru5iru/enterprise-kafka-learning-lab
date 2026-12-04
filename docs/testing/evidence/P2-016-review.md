# P2-016 verification

**Date:** 2026-12-04 (Asia/Colombo). **Review:** executing-agent self-review; no independent approval claimed.
**Pre-task main:** `dcbd0cc8e7ef54b012f8b1523630d002add7ca36`. **Dependency:** P2-015 Done; user-authorized PR8 merge preserved15582e6. Prior branch deleted locally/remotely after clean-tree, exact-tip, ancestry, protection/open-PR/worktree checks; intentional unmerged failure-probe preserved. P2-016 starts from this merged main.

## Scope and source review

Read AGENTS/README/task skill, roadmap/P2/exact CSV row, architecture, SSDLC/security baseline, Git workflow/DoD, learning template, ADR0002/0011/0015, P2-004 and P2-015 records and actual starter/quality/CI files. Official Spring7.1.0 DI, constructor autowiring, component scan, qualifiers and exception APIs reviewed2026-12-04; links are in the learning note. No changes to historical roadmap/phase checkboxes. Minimal actual task is constructor injection; the shared phase deliverable does not authorize properties/REST/containers.

Production graph: LearningGuide -> LearningObjectiveSource <- NativeKafkaLearningObjective. All types live in the application's learning capability package. Existing component scan discovers the two components; one constructor receives the sole implementation without Autowired. A final field and Objects.requireNonNull reject absent direct input. No service locator/concrete construction in consumer, setter, broad scan or dependency cycle. Static public learning metadata is not an event, Kafka connection or external configuration. No POM/dependency/workflow/main-method change; no significant ADR decision.

## Executed WSL commands

From repository root in Ubuntu WSL (existing Windows checkout):

```bash
bash scripts/wsl/lab.sh java --version
bash scripts/wsl/lab.sh sh mvnw --version
id -u
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
bash scripts/wsl/lab.sh mvn clean verify
python3 scripts/ci/verify-test-reports.py
```

Actual environment: OracleJDK25.0.5.1+4-LTS-20, wrapper Maven3.10.2, WSL2 Linux amd64, UID0. No tool installation or Windows Java/Maven execution. Each command exited0. Formatter applied only the new/changed Java layout before clean verification. Enforcer checks, formatting, Checkstyle, lint-as-errors compilation, tests and repackage passed. No dependency version was changed. Existing Spotless Unsafe deprecation warning remains and was not suppressed.

Abbreviated actual build/regression output (startup/environment metadata excluded):

```text
[INFO] BUILD SUCCESS
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 10.49 s -- in io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.030 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.167 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.504 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.164 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeIT
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: surefire-reports: 1 tests, zero failures/errors/skips
PASS: failsafe-reports: 1 tests, zero failures/errors/skips
```

## Positive, negative and failure observations

- LabStarterApplicationTest: one actual Boot context remains active/non-web, exactly one source exists and the managed guide returns the native-before-Spring objective. Context closes through try-with-resources.
- LearningGuideTest: two tests use a synthetic lambda without starting Spring and reject a null source immediately.
- LearningGuideWiringTest: two isolated AnnotationConfigApplicationContexts intentionally fail refresh. Missing dependency asserts UnsatisfiedDependencyException with exact NoSuchBeanDefinitionException root; ambiguity asserts NoUniqueBeanDefinitionException root. Both contexts close even after failure. Candidate names firstObjective/secondObjective deliberately do not match the constructor parameter objectiveSource.
- The negative fixtures emit expected refresh-cancellation WARN diagnostics: one candidate missing; two matching candidates found. These are synthetic safe bean names and no credentials/payloads. Exceptions are asserted, not broadly swallowed or relabeled success. No failing production graph/fixture is added to component scanning.
- CLI checks actual executable JAR structure, Java25 bytecode, Boot4.2.0/scoped runtime libraries, normal startup/exit within30s and invalid banner-mode startup rejection. They do not expose an endpoint or demonstrate Kafka behavior.

The initial aggregate CLI wording called all five tests a context smoke test. Only the string was corrected to "starter tests"; no assertions/gates/timeout were changed. Then these commands were executed again for the changed summary and report inspection, exit0:

```bash
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
python3 scripts/ci/prepare-test-artifacts.py applications/lab-starter/target
```

```text
PASS: starter tests: 5 tests, zero failures/errors/skips
PASS: executable Boot 4.2.0 JAR, Java 25 bytecode, scoped runtime dependencies
PASS: packaged java -jar startup marker and normal exit within 30 seconds
PASS: malformed banner-mode rejected with nonzero exit and startup failure diagnostic
Prepared 3 sanitized JUnit reports; no properties/output/failure text
PASS: three sanitized starter suites; no properties, captured output or failure text
```

Additional actual XML inspection used Python ElementTree: exactly3 starter ci-reports XML files; no properties/system-out/system-err elements and no non-whitespace element text. No raw startup/stack/environment output committed.

## Executed document/artifact completion check

Portable Python executed from repository root after runtime checks (reads existing reports/JAR; does not claim to rerun compilation):

```python
import ast,subprocess,xml.etree.ElementTree as E
from pathlib import Path
from zipfile import ZipFile
expected={
 'io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest':1,
 'io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest':2,
 'io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest':2}
reports=list(Path('applications/lab-starter/target/surefire-reports').glob('TEST-*.xml'))
assert len(reports)==3
observed={}
for report in reports:
 suite=E.parse(report).getroot();name=suite.attrib['name'];count=int(suite.attrib['tests'])
 assert suite.tag=='testsuite' and all(int(suite.attrib[k])==0 for k in ['failures','errors','skipped'])
 assert len(suite.findall('testcase'))==count
 observed[name]=count
 print('PASS: '+name+': '+str(count)+' executed, zero failures/errors/skips')
assert observed==expected
with ZipFile('applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar') as jar:
 for name in ['LearningGuide','LearningObjectiveSource','NativeKafkaLearningObjective']:
  code=jar.read('BOOT-INF/classes/io/github/ru5iru/kafkalab/starter/learning/'+name+'.class')
  assert code[:4]==b'\xca\xfe\xba\xbe' and int.from_bytes(code[6:8],'big')==69
 assert not any('junit' in path for path in jar.namelist() if path.startswith('BOOT-INF/lib/'))
print('PASS: all three DI types packaged as Java25 bytecode; no JUnit runtime libraries')
assert not subprocess.check_output(['git','diff','--name-only','--','pom.xml','applications/lab-starter/pom.xml','.mvn','.github/workflows','scripts/wsl','applications/lab-starter/src/main/java/io/github/ru5iru/kafkalab/starter/LabStarterApplication.java'],text=True).strip()
ast.parse(Path('scripts/ci/verify-starter.py').read_text(encoding='utf-8'))
assert 'starter tests: {total}' in Path('scripts/ci/verify-starter.py').read_text()
print('PASS: no dependency/version/workflow/main/config changes; summary-only verifier update')
```

Actual exit0 output:

```text
PASS: io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest: 1 executed, zero failures/errors/skips
PASS: io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest: 2 executed, zero failures/errors/skips
PASS: io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest: 2 executed, zero failures/errors/skips
PASS: all three DI types packaged as Java25 bytecode; no JUnit runtime libraries
PASS: no dependency/version/workflow/main/config changes; summary-only verifier update
```

## SSDLC, integrity and limitations

Self-review covers constructor invariants, source direction, bounded package scan, non-null/zero/two-candidate failures, test scope and no new dependencies/network/config/secrets. CI already builds this independent application and sanitizes all suites; its workflow/security permissions/pins are unchanged. Final hosted branch/PR results are recorded in the PR after publication; none are invented here. Security/scanning, Kafka/DB/web/image integration and cycle/qualifier selection tests are not claimed. WSL UID0, existing warning/private-reporting limitations and P2-032 SCA work remain.

Completion/publication gates preserve all726 task IDs/order/dependencies and15 phases,20 physical CSV columns (18 named plus2 inherited empty), UTF-8 without BOM and727 CRLF records. Only P2-016 Status/Completed_Date/Notes/Evidence_Link may change. All11 note sections/local links, exact task-file scope, working/staged whitespace and common credential patterns are checked before committing. Task is locally accepted based on the executed checks; failures stop publication. Review role is author/agent only.

## Rollback and handoff

Ordinary scoped revert after reviewing dependent-task effects; no runtime configuration, schema, broker state or user data to migrate. Do not delete shared caches or rewrite published history. Learning record: [P2-016](../../learning-notes/P2/P2-016.md). Next task P2-017 remains Not Started; no automatic continuation or merge of the new task is included.
