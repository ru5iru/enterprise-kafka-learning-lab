# P2-018 verification

**Date:** 2026-12-04 (Asia/Colombo). **Reviewer:** executing agent; self-review, no independent approval.
**Pre-task main:** `f7112560d948ba8ee83f5451282be3a90d61742c`. Dependency P2-017 Done. GitHub API verified PR #10 merged with original head `ab4e28d99f11e0aed037b0c6caad395739cbb7dd`. Fast-forwarded local main; checked source tip/ancestry/content preservation, clean tree, worktrees, no open source PR and remote protection before deleting only its branch locally/remotely. Unmerged failure-probe branch preserved.

## Scope and review

Read repository AGENTS/README, task skill/workflow/template/DoD, roadmap/P2/exact task/dependency rows, architecture/SSDLC/security/Git rules, configuration policy, prior P2-017 record and ADR-0011/0015. Official Boot 4.2.0 profiles/external-configuration docs reviewed 2026-12-04; links in the learning record. Existing JDK 25.0.5.1/Maven 3.10.2/Boot 4.2.0 pins retained; no installation or version change.

Two resource overlays change only public objective text. Six real-context tests verify active profiles and resolved record/guide behavior. CLI verifier additionally checks JAR resources and launches each profile explicitly. No production Java, bean graph, POM, dependency, workflow, REST, Kafka, database, secret or container change. Configuration/CI docs and application instructions reflect current behavior. No significant architecture/security decision requiring a new ADR; historical notes/roadmap stay intact.

Self-review considers trusted operator input, profile syntax versus allowlisting, unknown fallback, last-wins/source precedence and secret leakage. No secret/security toggle or new listener; fixed public labels only in summaries. General binding diagnostics and record toString remain unsuitable for secrets. WSL UID0, existing formatter warning and prior private-reporting limitation remain; SCA/security hardening are not claimed.

## Initial failure, diagnosis and correction

First formatting command passed. The first app clean verify ran 14 tests: 13 passed, one assertion failed in rejectsAMalformedProfileNameBeforeStartup. Boot had correctly rejected `invalid/profile`, but the test expected that string in the outer message. Actual sanitized exception chain:

```text
IllegalStateException: Invalid profile property value found in Environment under 'spring.profiles.active'
Caused by: IllegalStateException: Profile 'invalid/profile' must contain a letter, digit or allowed char ('-', '_', '.', '+', '@')
```

Corrected the test to check the outer setting name and the typed nested cause containing the malformed name. Did not disable validation or accept arbitrary failures. The fail-fast command pipeline stopped before packaged/root checks; those ran only after correction. No failed attempt is relabeled passed.

## Successful WSL build and packaged checks

Commands executed inside Ubuntu WSL against the existing Windows checkout, from repository root:

```bash
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml spotless:apply
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh python3 scripts/ci/verify-starter.py
bash scripts/wsl/lab.sh mvn clean verify
python3 scripts/ci/verify-test-reports.py
```

Corrected pipeline exited0; actual abbreviated output (raw startup/stack/path/environment metadata omitted):

```text
[INFO] BUILD SUCCESS
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 11.06 s -- in io.github.ru5iru.kafkalab.starter.ApplicationPropertiesTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.979 s -- in io.github.ru5iru.kafkalab.starter.EnvironmentProfilesTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.786 s -- in io.github.ru5iru.kafkalab.starter.LabStarterApplicationTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.021 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideTest
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.105 s -- in io.github.ru5iru.kafkalab.starter.learning.LearningGuideWiringTest
[INFO] Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: starter tests: 14 tests, zero failures/errors/skips
PASS: executable Boot 4.2.0 JAR, Java 25 bytecode, scoped runtime dependencies
PASS: packaged java -jar startup marker and normal exit within 30 seconds
PASS: packaged local/ci profile resources, activation markers and normal exits
PASS: malformed banner-mode rejected with nonzero exit and startup failure diagnostic
[INFO] You have 0 Checkstyle violations.
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.248 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.164 s -- in io.github.ru5iru.kafkalab.buildverification.ToolchainProbeIT
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
PASS: surefire-reports: 1 tests, zero failures/errors/skips
PASS: failsafe-reports: 1 tests, zero failures/errors/skips
```

Application:14 tests in five suites (property3, profile6, smoke1, plain DI2, context-wiring failures2). Tooling:one unit and one integration test. All zero failures/errors/skips. Enforcer/compiler lint-as-errors, formatter, Checkstyle and repackage passed. Existing sun.misc.Unsafe::staticFieldBase warning from Spotless remains unsuppressed; no dependency upgrade was hidden in this task.

Profile tests cover local/ci separately, both list orders within one test, CLI objective override, valid unknown `locla` fallback and malformed-name rejection. Positive contexts assert inherited application name, exact active array and both typed/injected objective. All contexts close. Base regression tests still check the original default. The CI verifier requires both profile files inside BOOT-INF/classes and real `java -jar` activation/start markers and normal exit, bounded30-seconds per launch. Invalid banner-mode remains a separate nonzero startup failure check. Objective values are asserted by contexts/probe, not exposed by application logs.

## Probe fixture correction

The first temporary driver placed an external application.properties beside its compiled probe classes and put that directory on the classpath. Its first default assertion failed; this setup allowed the supposed external fixture to participate as classpath config. A diagnostic attempt also hit the existing30-second child timeout; it was terminated by subprocess.run and is not counted as a successful experiment. Separated compiled classes into a classes directory and config fixtures into a distinct external directory, neither relying on accidental search paths. Retained the30-second child limit and reran the full driver. No application change, gate suppression or timeout increase was used. Successful evidence below uses the corrected isolated fixture layout.

## Seven isolated JVM experiments

Copy this complete portable Python to a temporary file and run `bash scripts/wsl/lab.sh python3 /tmp/p218-profiles-probe.py` after the successful app build. The agent executed this exact body through Linux Python stdin via the launcher. It resolves only existing runtime dependencies, compiles a temporary Java 25 probe with lint-as-errors and uses owned heap-capped JVMs with30-second bounds. It never mutates the parent test JVM system properties or prints the environment/resolved config. Temporary source/classes/config are removed by TemporaryDirectory.

```python
import os,subprocess,tempfile
from pathlib import Path
source=r'''package io.github.ru5iru.kafkalab.profileprobe;
import io.github.ru5iru.kafkalab.starter.LabStarterApplication;
import io.github.ru5iru.kafkalab.starter.learning.LearningGuide;
import io.github.ru5iru.kafkalab.starter.learning.StarterProperties;
import java.util.Arrays;
import org.springframework.boot.SpringApplication;
public final class ProfileProbe {
    private ProfileProbe() {}
    public static void main(String[] args) {
        try (var context = new SpringApplication(LabStarterApplication.class)
                .run(Arrays.copyOfRange(args, 2, args.length))) {
            if (!args[0].equals(String.join(",", context.getEnvironment().getActiveProfiles()))
                    || !args[1].equals(context.getBean(StarterProperties.class).learningObjective())
                    || !args[1].equals(context.getBean(LearningGuide.class).objective())
                    || !Arrays.equals(new String[] {"default"}, context.getEnvironment().getDefaultProfiles())) {
                throw new AssertionError("Profile selection or typed/injected value mismatch");
            }
            System.out.println("PROFILE_CHECK_PASS");
        }
    }
}
'''
with tempfile.TemporaryDirectory(prefix='p218-profiles-') as name:
    work=Path(name);cpfile=work/'classpath.txt';classes=work/'classes';classes.mkdir();external=work/'external';external.mkdir()
    result=subprocess.run(['sh','mvnw','-f','applications/lab-starter/pom.xml','dependency:build-classpath','-DincludeScope=runtime','-Dmdep.outputFile='+str(cpfile)],capture_output=True,text=True,timeout=180)
    assert result.returncode==0,'Existing runtime classpath resolution failed'
    classpath=str(Path.cwd()/'applications/lab-starter/target/classes')+':'+cpfile.read_text().strip()
    home=Path(os.environ['JAVA_HOME']);sourcefile=work/'ProfileProbe.java';sourcefile.write_text(source,encoding='utf-8')
    result=subprocess.run([str(home/'bin/javac'),'--release','25','-proc:none','-Xlint:all','-Werror','-cp',classpath,'-d',str(classes),str(sourcefile)],capture_output=True,text=True,timeout=30)
    assert result.returncode==0,result.stderr
    base=external/'application.properties';base.write_text('lab.starter.learning-objective=External base objective\n',encoding='utf-8')
    local=external/'application-local.properties'
    localtext='Practice native Kafka client foundations in the local lab.'
    citext='Verify repeatable Kafka learning experiments in CI.'
    cases=[
        ('no selection: base with default fallback','','Learn native Kafka clients before Spring Kafka.',None,[],[]),
        ('environment selects local','local',localtext,'local',[],[]),
        ('JVM ci replaces environment local','ci',citext,'local',['-Dspring.profiles.active=ci'],[]),
        ('CLI local replaces JVM ci and environment ci','local',localtext,'ci',['-Dspring.profiles.active=ci'],['--spring.profiles.active=local']),
        ('external base overrides packaged local','local','External base objective','local',[],['--spring.config.additional-location='+external.as_uri()+'/']),
        ('external local overrides external base','local','External local objective','local',[],['--spring.config.additional-location='+external.as_uri()+'/'])]
    for i,(label,profiles,objective,envprofile,jvm,args) in enumerate(cases):
        if i==5: local.write_text('lab.starter.learning-objective=External local objective\n',encoding='utf-8')
        env=os.environ.copy()
        for key in ('SPRING_PROFILES_ACTIVE','LAB_STARTER_LEARNINGOBJECTIVE'):env.pop(key,None)
        if envprofile:env['SPRING_PROFILES_ACTIVE']=envprofile
        command=[str(home/'bin/java'),'-ea','-Xmx96m','-XX:-HeapDumpOnOutOfMemoryError',*jvm,'-cp',str(classes)+':'+classpath,'io.github.ru5iru.kafkalab.profileprobe.ProfileProbe',profiles,objective,*args]
        result=subprocess.run(command,env=env,capture_output=True,text=True,timeout=30)

        if result.returncode!=0 or 'PROFILE_CHECK_PASS' not in result.stdout:
            for line in (result.stdout+result.stderr).splitlines():
                if any(token in line for token in ('Exception:', 'Error:', 'Caused by:', 'AssertionError:', 'active:', 'default profile:')): print(line)
            raise AssertionError(label+' failed; remaining raw logs withheld')
        print('PASS: '+label+'; active profiles and typed/injected objective agree')
    local.write_text('spring.profiles.active=ci\n',encoding='utf-8')
    result=subprocess.run([str(home/'bin/java'),'-Xmx96m','-cp',str(classes)+':'+classpath,'io.github.ru5iru.kafkalab.profileprobe.ProfileProbe','local',localtext,'--spring.profiles.active=local','--spring.config.additional-location='+external.as_uri()+'/'],capture_output=True,text=True,timeout=30)
    output=result.stdout+result.stderr
    assert result.returncode!=0 and 'InvalidConfigDataPropertyException' in output and 'spring.profiles.active' in output,'Self-activation in profile-specific file was not rejected as expected'
    print('PASS: activation inside profile-specific file rejected with InvalidConfigDataPropertyException and nonzero exit')
print('PASS: seven owned JVM experiments completed; temporary files removed')
```

Actual exit0 output:

```text
PASS: no selection: base with default fallback; active profiles and typed/injected objective agree
PASS: environment selects local; active profiles and typed/injected objective agree
PASS: JVM ci replaces environment local; active profiles and typed/injected objective agree
PASS: CLI local replaces JVM ci and environment ci; active profiles and typed/injected objective agree
PASS: external base overrides packaged local; active profiles and typed/injected objective agree
PASS: external local overrides external base; active profiles and typed/injected objective agree
PASS: activation inside profile-specific file rejected with InvalidConfigDataPropertyException and nonzero exit
PASS: seven owned JVM experiments completed; temporary files removed
```

These establish six selected combinations, not every Boot source/import/group behavior. The unknown-profile/list-order cases are in persistent tests; environment/system replacement and external data cases are temporary experiments. The last case intentionally puts spring.profiles.active inside a profile-specific file: nonzero exit plus InvalidConfigDataPropertyException is required. No persistent external configuration is left behind.

## Artifact, documentation and tracker checks

A post-build Python check parsed all five Surefire XML suites, required exactly 14 cases and zero failures/errors/skips, and compared the exact three source resource byte sequences to their executable-JAR entries. It confirmed no production Java/POM/version/workflow changes. This complements packaged startup; it does not substitute for the tests.

The completion gate checks all 11 learning sections, local Markdown link targets, exact 11-file scope, unchanged task IDs/order/dependencies,15 phases and726 tasks. Ledger physical layout is20 columns (18 named plus2 inherited empty); UTF-8 without BOM,727 CRLF records retained. Only P2-018 Status/Completed_Date/Notes/Evidence_Link change; unknown owner/effort stay blank. Working and staged whitespace plus common private-key/token/credential-URL patterns are checked before commit. Hosted results are recorded separately in the PR after publication.

## Limitations and recovery

This is self-review, not independent approval. No profile group/include/conditional bean, arbitrary config location grouping/import, global allowlist, secret store/redaction, production security, Kafka/HTTP/DB behavior, load test, vulnerability scan or container experiment is claimed. P2-031 owns broader typed validation; P2-032 SCA; P3/P9 Kafka/security; P2-034 image. CI replays persistent tests and packaged checks, not this temporary driver.

Remove all profile selectors and external overrides to restore base selection with the same JAR. Ordinary scoped code revert plus both clean builds/verifier rolls back implementation; no persistent state/schema/cache deletion or history rewriting. [Task learning record](../../learning-notes/P2/P2-018.md) explains decisions, alternatives, risks and lessons. P2-019 remains Not Started.
