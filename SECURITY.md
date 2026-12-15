# Security policy

This is a learning lab, not a production system. The current application has **no login and no
encryption** and listens only on your own machine. Use made-up data and keep it that way.

## Reporting a problem

Report security problems to the repository owner privately. Use GitHub's "Report a vulnerability"
button on the [security page](https://github.com/ru5iru/enterprise-kafka-learning-lab/security) if
it is shown. If it is not, open an issue that only asks for a private contact, with no details.
There is no promised response time.

## If a secret is committed

Replace (rotate) it first. Deleting the file does not remove it from Git history.

Encryption, access control and scanning are added by tasks 11, 20, 21 and 26 of the
[learning plan](docs/roadmap/PLAN.md). They do not exist yet.
