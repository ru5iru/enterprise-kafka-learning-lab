# Rules for AI agents

**Learning is the product.** The owner is learning Kafka, Spring Boot and how to run them safely.

## Work

- The plan is `docs/roadmap/PLAN.md`. Do one task at a time, in order, unless asked otherwise.
- Choose the simplest design that keeps security, reliability and maintainability. Explain it.
- Do not add a technology or a layer without saying what problem it solves.
- Never tick **Learned**. Only the owner does that.
- Never say something was built or tested when it was not.

## Lessons

- Follow `docs/learning-notes/TEMPLATE.md`.
- Write for someone new to the subject. Define each term before using it.
- Include activities (run a command, call the app, break something) wherever they help, with the
  expected result and why it happens.
- Take expected results from a real run.

## Git

- Start a new branch for each task, named `<type>/LP-<task number>-<short-name>`.
- After the task: commit, push and open a pull request. Do not merge unless asked.
- Use Conventional Commits, and add to every commit:
  `Co-Authored-By: ru5iru <92708089+ru5iru@users.noreply.github.com>`
- Never force-push, and never commit secrets, keys or personal data.

## Code

- Java 25, Spring Boot, Maven. Native Kafka clients first, then Spring Kafka.
- Cover success and failure cases with tests.
- Build and check with `bash scripts/wsl/lab.sh mvn clean verify`.
