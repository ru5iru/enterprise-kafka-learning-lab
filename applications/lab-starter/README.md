# Spring Boot learning starter

A very small web application used to learn how Spring works before Kafka is added. It has no
Kafka, database or login yet, and it only listens on your own machine (`127.0.0.1`).

## Run it

[Set up your computer](../../docs/SETUP.md) first. From the repository root, in Ubuntu WSL:

```bash
bash scripts/wsl/lab.sh sh mvnw -f applications/lab-starter/pom.xml clean verify
bash scripts/wsl/lab.sh java -jar applications/lab-starter/target/lab-starter-0.1.0-SNAPSHOT.jar
```

Leave it running. In a second terminal:

```bash
bash scripts/lab/try-app.sh
```

## What it offers

| Request | Result |
|---|---|
| `GET /api/learning-objective` | The configured learning objective |
| `POST /api/learning-objective/preview` | Echoes your objective back if it is 1 to 160 characters and not blank. Nothing is saved |

Errors come back as `application/problem+json` with `type`, `title`, `status`, `detail` and a
`code` such as `INVALID_REQUEST`. They never repeat what you sent. The application log says why a
request was refused, naming the field and rule, again without the value.

## Settings

| Setting | Meaning |
|---|---|
| `lab.starter.learning-objective` | Text returned by the `GET` request. Must not be blank, or the app does not start |
| `--spring.profiles.active=local` or `ci` | Uses the objective from `application-local.properties` or `application-ci.properties` |

This value is shown to anyone who calls the app, so never put a secret in it.

## How the code fits together

`LearningObjectiveController` receives a `LearningObjectiveSource`. At run time Spring supplies
`ConfiguredLearningObjective`, which reads `StarterProperties`. A test supplies its own source.
`GlobalHttpExceptionHandler` turns every web error into the safe shape above.
