# Learning plan

26 tasks: first fix what exists, then learn Kafka. This file is the only place progress is tracked.

Each task builds something that runs, comes with a lesson you can follow by doing, and ends with a
question you should be able to answer without looking.

- **Built**: the code or document exists and its checks pass.
- **Learned**: only you tick this, after doing the activities and answering the question.

## Stage 1: fix what exists

| # | Task | You build | Done when | Built | Learned |
|---|---|---|---|---|---|
| 1 | Get CI green | Working downloads; no banned-library check | CI passes | ✅ | |
| 2 | Clean up the app | Useful error logs, one validation style, Spring test tools | Tests pass and you can trace a request | ✅ | |
| 3 | Clean up the repository | One plan, one tracker, fewer process files | One place says what is next | ✅ | |
| 4 | Start-here page | Overview, glossary, setup guide, lesson template | You can set up the lab from the guide | ✅ | |
| 5 | Lesson: the Spring app | How requests, settings, validation and errors work | You can explain how Spring connects objects | ✅ | |
| 6 | Lessons: foundations | Java, Maven, testing and Git workflow | Each topic has one clear home | ✅ | |

## Stage 2: Kafka basics

| # | Task | You build | You can answer | Built | Learned |
|---|---|---|---|---|---|
| 7 | First message | Broker in Docker Compose, a topic, console producer and consumer | What happens to a message after I send it? | ✅ | |
| 8 | Producer and consumer in Java | Plain Kafka clients with error handling and clean shutdown | When is a message really sent, and really processed? | ✅ | |
| 9 | Partitions, keys and groups | Experiments with several consumers | Why did this consumer get this message? | ✅ | |
| 10 | Spring Kafka | The same flow in Spring, tested against a real broker | What does Spring do that I did by hand? | ✅ | |

## Stage 3: an event-driven system

| # | Task | You build | You can answer | Built | Learned |
|---|---|---|---|---|---|
| 11 | Production basics | Structured logs, health, metrics, container image, dependency scan | How do I know a service is healthy and safe to ship? | | |
| 12 | Four services and their events | Order, Payment, Inventory, Notification with a shared event format | Why does Order not call Payment directly? | | |
| 13 | Inside a cluster | Three brokers, replication, failover, retention | What happens when a broker dies? | | |
| 14 | Delivery guarantees | Experiments on acknowledgements, commits and duplicates | When can a message be lost or processed twice? | | |
| 15 | Handling failures | Retries, dead-letter topic, replay, consumer lag | Where does a message go when processing keeps failing? | | |
| 16 | Transactions | A transactional read and write | What does "exactly once" cover, and what not? | | |
| 17 | Event schemas | Schema registry and compatibility checks | How do I change an event without breaking readers? | | |
| 18 | Database and outbox | PostgreSQL per service, outbox publisher, deduplication | How do the database and Kafka stay in agreement? | | |
| 19 | Sagas | A multi-service order with compensation | How do I undo work across services? | | |

## Stage 4: run it safely

| # | Task | You build | You can answer | Built | Learned |
|---|---|---|---|---|---|
| 20 | Encryption | TLS and mutual TLS | Who is proving what to whom? | | |
| 21 | Access control | SASL, Kafka ACLs, secured REST endpoints | Who may connect, and what may they do? | | |
| 22 | Observability | Logs, metrics, traces, dashboards, alerts | How do I find the cause of a problem? | | |
| 23 | Performance | Load tests and tuning | What limits throughput here? | | |
| 24 | Failure drills | Broker, network and database failures, then recovery | What is lost, and how long does recovery take? | | |
| 25 | Kubernetes | The lab running on a local cluster | What changes when the platform restarts things for me? | | |
| 26 | Delivery pipeline and capstone | Build, scan, deploy and roll back; final review | Can I explain the whole system end to end? | | |

## Optional extras

Change data capture with Debezium, Protobuf, OAuth2 with Keycloak, Vault, MirrorMaker 2,
Resilience4j, Helm and image signing. Do these only if they interest you.

## History

This plan replaces an earlier 726-task checklist (phases P0 to P14), which remains in Git history.
Some older records still mention those phase numbers.
