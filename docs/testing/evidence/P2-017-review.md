# P2-017 verification

**Date:** 2026-12-04 (Asia/Colombo). **Reviewer:** executing agent; self-review, no independent approval claimed.
**Pre-task main:** `cafab3f58ec4b9eef18577ce31927f0b1c39f47c`. **Dependency:** P2-016 Done. User had already merged PR9; API confirmed merged state and original head1d4d3e0. Local main fast-forwarded to the merge. Source branch removed locally/remotely only after clean-tree, exact-tip, ancestry, open-PR, protection and worktree checks. Intentional unmerged CI failure probe preserved.

## Scope, sources and SSDLC review

Read AGENTS, README, task execution skill/workflow/template/DoD, roadmap/P2/exact row, architecture/SSDLC/security/Git instructions, configuration policy, ADR0011/0015, P2-016 notes and actual source/build/CI files. Boot4.2.0 external configuration, ConfigurationProperties and explicit registration APIs reviewed2026-12-04; links in the task note. Retain existing JDK25.0.5.1/Maven3.10.2/Boot4.2.0 pins; no upgrade or installation claimed.

Minimal change: two public packaged settings, one typed record registered explicitly, configured objective provider through existing interface/guide, real override/failure tests and required docs/tracker. No profiles, REST, Kafka/DB/container capability, new dependency/POM/plugin/workflow or script change. One required non-blank invariant follows the existing configuration policy; broader typed/unknown-field/security validation remains P2-031. No significant architecture/security decision requires a new ADR.

Security review: public synthetic metadata only; no secret files, raw environment dump, connection string, production data or external listener. Constructor exception excludes the input value, but general Boot binding diagnostics/record toString can expose values: not a redaction feature. Exact environment spelling and trusted operator input boundary are documented. WSL UID0, formatter Unsafe warning and private-reporting limitation remain; no SCA/SBOM guarantee. No blocking task-scoped finding.

## Executed build and CLI checks

Inside Ubuntu WSL from repository root in the existing Windows checkout:

```bash
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
bash scripts/wsl/lab.sh mvn clean verify
python3 scripts/ci/verify-test-reports.py
```

All commands exited0. Actual abbreviated output, excluding raw startup/stack/path/environment metadata:

```text
[INFO] BUILD SUCCESS
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 10.89 s -- in io.github.ru5iru.kafkalab.starter.ApplicationPropertiesTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.702 s -- in io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.010 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.088 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: starter tests: 8 tests, zero failures/errors/skips
PASS: executable Boot 4.2.0 JAR, Java 25 bytecode, scoped runtime dependencies
PASS: packaged java -jar startup marker and normal exit within 30 seconds
PASS: malformed banner-mode rejected with nonzero exit and startup failure diagnostic
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.261 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.250 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeIT
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: surefire-reports: 1 tests, zero failures/errors/skips
PASS: failsafe-reports: 1 tests, zero failures/errors/skips
```

The formatter normalized new/changed Java before the build. Application suite: eight tests in four suites; zero failures/errors/skips. Tooling: one unit and one integration test, also zero failures/errors/skips. Style/compiler/Enforcer/repackage passed; existing Unsafe warning remains unsuppressed.

The full Boot smoke test checks framework name, original objective, single source and non-web context. Three new property tests check CLI override, blank rejection and missing required objective after `spring.config.location=optional:classpath:/p217-absent.properties` removes packaged defaults. Both invalid cases assert BeanCreationException with the specific IllegalArgumentException root/message. They do not just accept any startup error. The optional missing file is deliberate: optionality suppresses file-not-found, not the required value invariant. Existing DI null/substitution/zero/two-candidate tests remain.

## Executed five-source precedence experiment

Copy the complete Python block below to a temporary file, inspect it, then run `bash scripts/wsl/lab.sh python3 /tmp/p217-properties-probe.py` inside WSL at repository root after the build. The executing agent ran this exact body using Linux Python through bash stdin; no Windows Java/Maven execution. It resolves only the existing runtime classpath, compiles one temporary probe with Java25 lint-as-errors, and starts five owned heap-capped JVMs with bounded waits. Both the typed record and injected guide must agree with the expected synthetic value. Only fixed pass labels are published; raw output and temporary source/classes/file are discarded.

```python
import os,subprocess,tempfile
from pathlib import Path
root=Path.cwd()
source=r'''package io.github.ru5iru.kafkalab.configurationprobe;
import io.github.ru5iru.kafkalab.starter.LabStarterApplication;
import io.github.ru5iru.kafkalab.starter.learning.LearningGuide;
import io.github.ru5iru.kafkalab.starter.learning.StarterProperties;
import java.util.Arrays;
import org.springframework.boot.SpringApplication;
public final class PropertySourceProbe {
    private PropertySourceProbe() {}
    public static void main(String[] args) {
        try (var context = new SpringApplication(LabStarterApplication.class)
                .run(Arrays.copyOfRange(args, 1, args.length))) {
            if (!args[0].equals(context.getBean(StarterProperties.class).learningObjective())
                    || !args[0].equals(context.getBean(LearningGuide.class).objective())) {
                throw new AssertionError("Typed configuration and injected result mismatch");
            }
            System.out.println("PROPERTY_SOURCE_CHECK_PASS");
        }
    }
}
'''
with tempfile.TemporaryDirectory(prefix='p217-properties-') as name:
    work=Path(name);classpath_file=work/'classpath.txt'
    result=subprocess.run(['bash','scripts/wsl/lab.sh','sh','mvnw','-f','applications/lab-starter/pom.xml','dependency:build-classpath','-DincludeScope=runtime','-Dmdep.outputFile='+str(classpath_file)],capture_output=True,text=True,timeout=180)
    assert result.returncode==0,'Runtime classpath resolution failed; inspect local diagnostics'
    classpath=str(root/'applications/lab-starter/target/classes')+':'+classpath_file.read_text().strip()
    java_home=Path(os.environ['JAVA_HOME']);java_file=work/'PropertySourceProbe.java';java_file.write_text(source,encoding='utf-8')
    result=subprocess.run([str(java_home/'bin/javac'),'--release','25','-proc:none','-Xlint:all','-Werror','-cp',classpath,'-d',str(work),str(java_file)],capture_output=True,text=True,timeout=30)
    assert result.returncode==0,result.stderr
    config=work/'external.properties';config.write_text('lab.starter.learning-objective=External objective\n',encoding='utf-8')
    additional='--spring.config.additional-location='+config.as_uri()
    cases=[
        ('packaged defaults','Learn native Kafka clients before Spring Kafka.',False,[],[]),
        ('external file overrides packaged defaults','External objective',False,[],[additional]),
        ('environment overrides external file','Environment objective',True,[],[additional]),
        ('JVM property overrides environment and file','System objective',True,['-Dlab.starter.learning-objective=System objective'],[additional]),
        ('command line overrides JVM/environment/file','CLI objective',True,['-Dlab.starter.learning-objective=System objective'],[additional,'--lab.starter.learning-objective=CLI objective'])]
    for label,expected,with_env,jvm_args,app_args in cases:
        environment=os.environ.copy();environment.pop('LAB_STARTER_LEARNINGOBJECTIVE',None)
        if with_env:environment['LAB_STARTER_LEARNINGOBJECTIVE']='Environment objective'
        command=[str(java_home/'bin/java'),'-ea','-Xmx96m','-XX:-HeapDumpOnOutOfMemoryError',*jvm_args,'-cp',str(work)+':'+classpath,'io.github.ru5iru.kafkalab.configurationprobe.PropertySourceProbe',expected,*app_args]
        result=subprocess.run(command,env=environment,capture_output=True,text=True,timeout=30)
        assert result.returncode==0 and 'PROPERTY_SOURCE_CHECK_PASS' in result.stdout,label+' failed; raw logs not published'
        print('PASS: '+label+'; typed record and injected guide agree')
print('PASS: five isolated WSL source-precedence cases; no profile, dependency, credential or environment dump; temporary source/classes/file removed')
```

Actual Python exit0 output:

```text
PASS: packaged defaults; typed record and injected guide agree
PASS: external file overrides packaged defaults; typed record and injected guide agree
PASS: environment overrides external file; typed record and injected guide agree
PASS: JVM property overrides environment and file; typed record and injected guide agree
PASS: command line overrides JVM/environment/file; typed record and injected guide agree
PASS: five isolated WSL source-precedence cases; no profile, dependency, credential or environment dump; temporary source/classes/file removed
```

This verifies packaged default < additional external file < OS environment < JVM system property < CLI for this setting. The environment case uses LAB_STARTER_LEARNINGOBJECTIVE (dash removed). It is an exercised subset of Boot sources, not a complete precedence/security certification. The separate JVMs avoid mutating shared test JVM system properties. No persistent external config or active profile was created.

## Executed artifact/document check

The following portable Python ran after runtime experiments. It reads actual reports/JAR, not a simulated build:

```python
import subprocess,xml.etree.ElementTree as E
from pathlib import Path
from zipfile import ZipFile
expected={'io.github.ru5iru.kafkalab.starter.ApplicationPropertiesTest':3,'io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest':1,'io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest':2,'io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest':2}
reports=list(Path('applications/lab-starter/target/surefire-reports').glob('TEST-*.xml'));assert len(reports)==4
observed={}
for path in reports:
 suite=E.parse(path).getroot();name=suite.attrib['name'];count=int(suite.attrib['tests'])
 assert suite.tag=='testsuite' and all(int(suite.attrib[k])==0 for k in ['failures','errors','skipped'])
 assert len(suite.findall('testcase'))==count
 observed[name]=count;print('PASS: '+name+': '+str(count)+' executed, zero failures/errors/skips')
assert observed==expected
resource=Path('applications/lab-starter/src/main/resources/application.properties')
values=dict(line.split('=',1) for line in resource.read_text().splitlines() if line and not line.startswith('#'))
assert values=={'spring.application.name':'kafka-lab-starter','lab.starter.learning-objective':'Learn native Kafka clients before Spring Kafka.'}
with ZipFile('applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar') as jar:
 assert jar.read('BOOT-INF/classes/application.properties')==resource.read_bytes()
 for name in ['ConfiguredLearningObjective','StarterProperties']:
  code=jar.read('BOOT-INF/classes/io/github/ru5iru/kafkalab/starter/learning/'+name+'.class')
  assert code[:4]==b'\xca\xfe\xba\xbe' and int.from_bytes(code[6:8],'big')==69
 assert 'BOOT-INF/classes/io/github/ru5iru/kafkalab/starter/learning/NativeKafkaLearningObjective.class' not in jar.namelist()
 assert not any('junit' in p for p in jar.namelist() if p.startswith('BOOT-INF/lib/'))
print('PASS: exact public defaults and typed/provider classes packaged; stale provider and JUnit runtime absent')
assert not subprocess.check_output(['git','diff','--name-only','--','pom.xml','applications/lab-starter/pom.xml','.mvn','.github/workflows','scripts'],text=True).strip()
assert not list(resource.parent.glob('application-*.properties')) and not list(resource.parent.glob('application*.y*ml'))
assert len(list(resource.parent.iterdir()))==1
print('PASS: no dependency/version/workflow/script or profile changes; one application.properties file')
```

Actual exit0 output:

```text
PASS: io.github.ru5iru.kafkalab.starter.ApplicationPropertiesTest: 3 executed, zero failures/errors/skips
PASS: io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest: 1 executed, zero failures/errors/skips
PASS: io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest: 2 executed, zero failures/errors/skips
PASS: io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest: 2 executed, zero failures/errors/skips
PASS: exact public defaults and typed/provider classes packaged; stale provider and JUnit runtime absent
PASS: no dependency/version/workflow/script or profile changes; one application.properties file
```

## Completion, limitations and rollback

Self-review compares concepts and source graph with P2 objectives, prior DI/lifecycle notes, actual tests/driver and official sources. Main method behavior remains a non-web start/normal exit; only property registration was added. Old fixed provider removed; clean build/JAR check prevents stale duplicate candidates. Updated current configuration contract and test counts; historical P2-016 note remains historical.

Final completion/publication gates preserve726 IDs/order/dependencies and15 phases,20 physical CSV columns (18 named plus2 inherited empty), UTF-8 without BOM and727 CRLF records. Only P2-017 Status/Completed_Date/Notes/Evidence_Link change. All11 note sections, local link targets, exact14-file scope, working/staged whitespace and common credential patterns are checked. Hosted checks are reported separately in the PR after publication; no invented run result. No additional test of profiles, wrong JVM option position, unknown-field rejection, rich constraints, client startup, secret providers, redaction, load, SCA or images is claimed. Existing tests/probes satisfy the scoped acceptance.

Rollback by ordinary scoped revert after reviewing downstream consumers, then both builds. Restore old provider if reverting; do not retain stale target classes. No durable state/schema migration, shared cache deletion or history rewriting. [Learning and decisions](../../learning-notes/P2/P2-017.md). Next P2-018 remains Not Started.
