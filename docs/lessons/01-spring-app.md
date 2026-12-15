# How the Spring Boot app works

- **Before this:** [setup](../SETUP.md), including a successful build
- **Afterwards you can:** follow a request through the app, and explain how Spring connects its objects
- **Plan task:** 5

Do the activities as you go. Guess each result before you run it. A wrong guess is where you learn.

## 1. What is it?

A small **web application**: a program that waits for requests and answers them. It is built with
**Spring Boot**, a framework that creates the program's objects, connects them, and starts a web
server for you.

It answers two requests:

| Request | What it does |
|---|---|
| `GET /api/learning-objective` | Returns a sentence read from the settings |
| `POST /api/learning-objective/preview` | Checks a sentence you send and echoes it back. Nothing is saved |

`GET` asks for something. `POST` sends something.

## 2. Why do we need it?

The four services you will build later are Spring Boot applications. When a Kafka program
misbehaves, you need to know whether the problem is Kafka or Spring. Learning Spring on a tiny app
first removes that doubt.

## 3. How does it work?

Imagine writing it without a framework. Your `main` method would create the settings object, then
the object that reads the objective, then the object that answers web requests, passing each into
the next, and then start a web server. That is manageable with three objects and painful with three
hundred.

Spring does that wiring:

1. `main` calls `SpringApplication.run`.
2. Spring searches the application's package for classes marked `@Component` or `@RestController`.
   This search is called **component scanning**.
3. It creates one object of each. An object Spring manages is called a **bean**.
4. When a constructor needs something, Spring passes in a matching bean. This is **dependency
   injection**.
5. It starts a web server (Tomcat) and waits for requests.

```mermaid
flowchart LR
  F[application.properties] --> P[StarterProperties]
  P --> C[ConfiguredLearningObjective]
  C -->|is a LearningObjectiveSource| W[LearningObjectiveController]
  T((Tomcat)) --> W
```

## 4. Where does it fit in this project?

It is the practice ground. There is no Kafka in it yet. From task 7 you add a broker, and from task
12 applications like this one send each other events.

## 5. How is it built here?

All code is under `applications/lab-starter/src/main/java/io/github/ru5iru/kafkalab/starter/`.

**The starting point**, `LabStarterApplication`:

```java
@SpringBootApplication
@EnableConfigurationProperties(StarterProperties.class)
public class LabStarterApplication {
    public static void main(String[] args) {
        SpringApplication.run(LabStarterApplication.class, args);
    }
}
```

The first line turns on component scanning and Spring Boot's automatic setup. The second says:
fill a `StarterProperties` object from the settings.

**The settings**, `learning/StarterProperties`:

```java
@Validated
@ConfigurationProperties(prefix = "lab.starter")
public record StarterProperties(@NotBlank String learningObjective) {}
```

A `record` is a short way to write a class that only holds values. The setting
`lab.starter.learning-objective` fills `learningObjective`. `@NotBlank` means it must contain text.

**What the controller needs**, `learning/LearningObjectiveSource`:

```java
public interface LearningObjectiveSource {
    String objective();
}
```

An **interface** says what something can do, not how. `ConfiguredLearningObjective` is the one
class that does it, by reading the settings. The controller only knows the interface, so a test can
give it a different source.

**The web part**, `http/LearningObjectiveController`:

```java
public LearningObjectiveController(LearningObjectiveSource source) { ... }

@PostMapping(value = "/api/learning-objective/preview", ...)
public LearningObjectiveResponse preview(@Valid @RequestBody LearningObjectiveRequest request) {
    return new LearningObjectiveResponse(request.objective());
}

public record LearningObjectiveRequest(@NotBlank @Size(max = 160) String objective) {}
```

`@RequestBody` turns the JSON you send into a Java object. `@Valid` checks its rules before your
method runs.

## 6. What happens behind the scenes?

```mermaid
sequenceDiagram
  participant You
  participant Tomcat
  participant Spring as Spring MVC
  participant C as Controller
  You->>Tomcat: POST preview, with JSON
  Tomcat->>Spring: the request
  Spring->>Spring: find the method, read JSON, check rules
  alt input is valid
    Spring->>C: preview(request)
    C-->>Spring: response object
    Spring-->>You: 200 and JSON
  else input is wrong
    Spring->>Spring: GlobalHttpExceptionHandler builds the error
    Spring-->>You: 400 and a safe explanation
  end
```

## 7. Try it

Run everything from the repository root in Ubuntu. You need two terminals: one for the application,
one for requests.

### Activity 1: start the app

**Do** (terminal 1):

```bash
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
```

**Expect** lines ending like this, and then the program keeps running:

```text
No active profile set, falling back to 1 default profile: "default"
Tomcat started on port 8080 (http) with context path '/'
Started LabStarterApplication in 1.164 seconds (process running for 1.467)
```

**Why:** Spring created the beans and Tomcat is waiting on port 8080. A **port** is a numbered door
on your computer. Your times will differ.

### Activity 2: send requests

**Do** (terminal 2). Before you run it, guess the status code for a blank sentence.

```bash
bash scripts/lab/try-app.sh
```

It uses `curl`, a program that sends web requests. Open the script and match each call to its
answer. **Expect:**

| # | Request | Answer | Why |
|---|---|---|---|
| 1 | Read the objective | `200` `{"objective":"Learn native Kafka clients before Spring Kafka."}` | The value in `application.properties` |
| 2 | Valid preview | `200` `{"objective":"Send my first Kafka message"}` | It passed both rules |
| 3 | Blank sentence | `400` `INVALID_REQUEST` | `@NotBlank` failed, so the controller never ran |
| 4 | Broken JSON | `400` `INVALID_BODY` | It could not be turned into a Java object |
| 5 | Plain text | `415` `UNSUPPORTED_MEDIA_TYPE` | The method only accepts JSON |
| 6 | `DELETE` | `405` `METHOD_NOT_ALLOWED` | The address exists, but not for that method |
| 7 | Unknown address | `404` `NOT_FOUND` | No method is mapped to it |

A full error answer looks like this:

```json
{"detail":"Request validation failed.","status":400,"title":"Bad Request","type":"about:blank","code":"INVALID_REQUEST"}
```

### Activity 3: read the log

**Do:** look at terminal 1. **Expect** one line per refused request, including:

```text
HTTP_CLIENT_ERROR status=400 code=INVALID_REQUEST fields=objective:NotBlank
HTTP_CLIENT_ERROR status=400 code=INVALID_BODY
HTTP_CLIENT_ERROR status=404 code=NOT_FOUND
```

You also see a Spring warning, `Request method 'DELETE' is not supported`.

**Why:** the log names the field and the broken rule, but never what you sent. Input can contain
passwords or personal data, and logs are copied to many places. The answer to the caller is just as
careful.

### Activity 4: change settings without changing code

Stop the app with Ctrl+C. Start it again with one of these added to the end of the command from
activity 1, then run `curl http://127.0.0.1:8080/api/learning-objective` in terminal 2.

| Add | Expect | Why |
|---|---|---|
| `--spring.profiles.active=local` | `Practice native Kafka client foundations in the local lab.` | The `local` profile loads `application-local.properties`, which replaces the value |
| `"--lab.starter.learning-objective=Set from the command line"` | `Set from the command line` | The command line beats the files |
| `--spring.profiles.active=locla` (a typo) | `Learn native Kafka clients before Spring Kafka.` | There is no `application-locla.properties`, and Spring does **not** complain |

The last one is a real trap. The only clue is the log line
`The following 1 profile is active: "locla"`. Always read it.

### Activity 5: make it refuse to start

**Do:** add `--lab.starter.learning-objective=` (nothing after `=`). **Expect:**

```text
APPLICATION FAILED TO START
    Property: lab.starter.learningObjective
    Value: ""
    Reason: must not be blank
```

**Why:** `@NotBlank` on the settings. Failing at startup is better than running with a bad setting
and finding out later.

### Activity 6: port already in use

**Do:** with the app running in terminal 1, start a second copy in terminal 2. **Expect:**

```text
Web server failed to start. Port 8080 was already in use.
```

**Why:** only one program can wait on a port. Adding `--server.port=8081` would work.

### Activity 7: remove a bean

Stop the app. In `learning/ConfiguredLearningObjective.java`, delete the line `@Component`. Guess
what happens, then:

```bash
bash scripts/wsl/lab.sh sh mvnw -DskipTests -Dspotless.check.skip=true package
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
```

**Expect** (package names shortened here):

```text
APPLICATION FAILED TO START
Parameter 0 of constructor in ...LearningObjectiveController required a bean of type
'...LearningObjectiveSource' that could not be found.
```

**Why:** without `@Component`, scanning skips the class, so Spring has nothing to pass to the
controller. The build succeeds because Java sees nothing wrong; only Spring knows at startup.

The two extra options skip the tests and the code layout check, which would otherwise stop you
because the now unused `import` line breaks the layout rule.

**Undo:** `git checkout -- applications/lab-starter/src/main/java`

### Activity 8: let a test catch a mistake

In `http/LearningObjectiveController.java`, change `@Size(max = 160)` to `@Size(max = 10)`. Guess
which test fails, then:

```bash
bash scripts/wsl/lab.sh sh mvnw clean test
```

**Expect:**

```text
LearningObjectiveControllerTest.acceptsTextWithinTheLengthLimit:57 Status expected:<200> but was:<400>
Tests run: 24, Failures: 1, Errors: 0, Skipped: 0
BUILD FAILURE
```

**Why:** that test sends 160 characters and expects success. It protects the rule from being
changed by accident.

**Undo:** `git checkout -- applications/lab-starter/src/main/java`, then rebuild with
`bash scripts/wsl/lab.sh sh mvnw clean verify`.

### How the tests are arranged

| Test | What it starts | Use it to |
|---|---|---|
| `LearningObjectiveControllerTest` (`@WebMvcTest`) | Only the web part, with a fake source | Check requests, validation and errors quickly |
| `LabStarterApplicationTest` (`@SpringBootTest`) | The whole app on a free port | Check that it really starts and answers |

## 8. Common mistakes

| Symptom | Cause | Fix |
|---|---|---|
| `required a bean of type ... could not be found` | A class is missing `@Component`, or sits outside the application's package | Add the annotation or move the class |
| A profile seems to be ignored | Its name is misspelled | Check the "profile is active" log line |
| Rules like `@NotBlank` are not applied | `@Valid` or `@Validated` is missing | Add it |
| `curl: (7) Failed to connect` | The app is not running | Start it and wait for "Started" |

## 9. Check yourself

1. Who creates `LearningObjectiveController`, and where does its `source` come from?

<details><summary>Answer</summary>

Spring creates it, and passes the `ConfiguredLearningObjective` bean into the constructor because
it is the only bean that is a `LearningObjectiveSource`.

</details>

2. Why does the controller depend on an interface instead of that class?

<details><summary>Answer</summary>

So the source can be swapped, for example by a test, without changing the controller.

</details>

3. A request has a blank sentence. Does `preview` run?

<details><summary>Answer</summary>

No. Validation happens first, and the error handler answers with `400`.

</details>

4. Why are rejected values not logged?

<details><summary>Answer</summary>

They may contain private data, and logs are widely copied and kept.

</details>

**Exercise:** add a rule that the previewed sentence must be at least 3 characters
(`@Size(min = 3, max = 160)`). Predict which existing test fails, run the tests, fix that test and
add one for the new rule.

<details><summary>Hint</summary>

One test sends a single character and expects success.

</details>

## Words introduced

Component scanning, bean, dependency injection, port, profile, interface, record. See the
[glossary](../GLOSSARY.md).
