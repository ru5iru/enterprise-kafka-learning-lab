# Building and testing with Maven

- **Before this:** [lesson 1](01-spring-app.md)
- **Afterwards you can:** build the project, run one test, and read a build failure
- **Plan task:** 6

## What and why

**Maven** turns source code into a running program. It downloads libraries (**dependencies**),
checks the code, compiles it, runs the tests and packages a **JAR** file. Doing these by hand would
be slow and differ on every computer.

`mvnw`, the **wrapper**, downloads the Maven version this project expects.

## How it works

Maven runs **phases** in a fixed order. Asking for one runs all the earlier ones.

```mermaid
flowchart LR
  A[validate<br>layout and code checks] --> B[compile] --> C[test] --> D[package<br>JAR] --> E[verify]
```

The files that describe the build are `pom.xml` (shared rules) and
`applications/lab-starter/pom.xml` (what the app needs). `clean` first deletes earlier output.

## Try it

### Activity 1: build and look at the result

**Do:**

```bash
bash scripts/wsl/lab.sh sh mvnw clean verify
ls applications/lab-starter/target
```

**Expect** `BUILD SUCCESS`, and among the files `lab-starter-0.1.0-SNAPSHOT.jar` and
`lab-starter-0.1.0-SNAPSHOT.jar.original`.

**Why:** `.original` holds only your classes. Spring Boot then repackages it with all the libraries
into the `.jar` you can run.

### Activity 2: see what you depend on

**Do:**

```bash
bash scripts/wsl/lab.sh sh mvnw -pl applications/lab-starter dependency:tree
```

**Expect** a tree that includes:

```text
org.springframework.boot:spring-boot-starter-webmvc:jar:4.2.0:compile
org.springframework.boot:spring-boot-starter-webmvc-test:jar:4.2.0:test
```

**Why:** you asked for a few "starters" and each brings more libraries. The last word is the
**scope**: `compile` ships with the app, `test` is only for tests. The version comes from Spring
Boot's list in the root `pom.xml`, so you do not choose each one.

### Activity 3: run one test class

**Do:**

```bash
bash scripts/wsl/lab.sh sh mvnw test -pl applications/lab-starter -Dtest=LearningObjectiveControllerTest
```

**Expect** `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

**Why:** some test methods run once per input value, so one class gives 13 runs. Running only what
you are working on is faster. `-pl` (project list) limits the command to one module; the repository
has more than one, and a `-Dtest` filter that matches nothing in another module makes it fail.

### Activity 4: break the layout

**Do:** open `LabStarterApplication.java`, put eight extra spaces before `public static void main`,
then:

```bash
bash scripts/wsl/lab.sh sh mvnw validate
```

**Expect** `BUILD FAILURE` with `The following files had format violations` and the lines it wants
changed. Repair it automatically:

```bash
bash scripts/wsl/lab.sh sh mvnw spotless:apply
```

**Why:** one agreed layout keeps reviews about behaviour, not spaces. The check runs in the first
phase, so you hear about it at once.

## Reading a failure

Find the **first** `[ERROR]` line, not the last. It usually names the file and line. A failing test
shows what was expected and what happened, as in lesson 1, activity 8.

## Common mistakes

| Symptom | Cause | Fix |
|---|---|---|
| `returned error: 429` or a download failure | The library server is limiting requests | Wait, then run again |
| An enforcer error about the Java or Maven version | A different version was used | Run through `scripts/wsl/lab.sh` |
| You changed code but nothing changed | You ran the old JAR | Build again before running |

## Check yourself

1. Does `test` run the layout check?

<details><summary>Answer</summary>Yes. `validate` comes before `test`.</details>

2. Why is the test library not inside the JAR?

<details><summary>Answer</summary>Its scope is `test`, so it is not needed to run the app.</details>

3. What is the wrapper for?

<details><summary>Answer</summary>So everyone builds with the same Maven version.</details>
