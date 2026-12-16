# Glossary

Short meanings. Lessons explain each idea properly when you reach it.

## Java, Spring and the web

| Term | Meaning |
|---|---|
| JDK | Java Development Kit: the tools that compile and run Java |
| Maven | Builds the project: downloads libraries, compiles, tests and packages |
| Maven wrapper (`mvnw`) | A script that fetches the right Maven version for this project |
| JAR | One file holding a compiled Java program |
| Spring Boot | A framework that creates and connects the parts of a Java application |
| Bean | An object that Spring creates and manages |
| Dependency injection | Giving an object what it needs from outside, instead of it creating that itself |
| Component scanning | Spring searching your packages for classes it should create |
| Port | A numbered door on a computer where one program waits for connections |
| Interface | A description of what an object can do, without saying how |
| Record | A short Java class that only holds values |
| Configuration property | A setting read from a file, the environment or the command line |
| Profile | A named set of settings, such as `local` or `ci` |
| HTTP | The protocol browsers and programs use to send requests and get answers |
| Endpoint | One address and method a program answers, such as `GET /api/learning-objective` |
| JSON | A text format for data: `{"name": "value"}` |
| Status code | The number in an HTTP answer: 2xx worked, 4xx your request was wrong, 5xx the server failed |
| Validation | Checking that input obeys the rules before using it |
| Loopback (`127.0.0.1`) | An address that only your own computer can reach |

## Working on the project

| Term | Meaning |
|---|---|
| WSL | Windows Subsystem for Linux: Linux running inside Windows |
| Branch | A separate line of work in Git |
| Commit | A saved set of changes, with a message |
| Pull request (PR) | A proposal to merge a branch, where changes are reviewed |
| CI | Continuous integration: a server builds and tests every pull request |
| Container / Docker | A packaged program with what it needs to run / the tool that runs containers |

## Kafka (from task 7)

| Term | Meaning |
|---|---|
| Event (record, message) | One fact written to Kafka |
| Broker | A Kafka server that stores records and serves them |
| Topic | A named stream of records, such as `orders` |
| Partition | One ordered slice of a topic |
| Offset | A record's position number within a partition |
| Producer / consumer | A program that writes records / reads them |
| Consumer group | Consumers that share the work of reading a topic |
| Key | A value that decides which partition a record goes to |
| Acknowledgement (ack) | The broker's reply that it has a record |
| Lag | How many records a consumer group is behind the end of the log |
| Volume | Storage that Docker keeps outside a container, so data survives removing it |
| Docker Compose | Starts containers described in a YAML file |
| Log segment | A file on disk that holds a partition's records |
| Callback | Code the Kafka client runs when the broker has answered a send |
| Commit | Saving a consumer group's position in Kafka |
| At least once / at most once | Delivery where a crash may repeat records / may lose them |
| Shutdown hook | Code the JVM runs when the program is told to stop |
| Advertised listener | The address a broker tells clients to use when they reconnect |
| Key | An optional label on a record; the same key always goes to the same partition (while the partition count stays the same) |
| Rebalance | The group dividing its partitions again after a consumer joins or leaves |
| Group coordinator | The broker that manages a consumer group's members |
| Skew | Work spread unevenly, for example because few keys are used |
| KafkaTemplate | Spring's helper for sending records |
| Listener container | Spring's poll loop that calls your `@KafkaListener` method |
| Backoff | The pause and number of retries before giving up on a failing record |
| Embedded broker | A real Kafka broker started inside a test |
| KRaft | Kafka's built-in way of managing its cluster |
| Controller | The part of the cluster that keeps track of brokers, topics and leaders |
| Replication / leader | Copies of a partition on several brokers / the copy that handles writes |
| ISR | In-sync replicas: the copies that are keeping up with the leader |
| Idempotent | Doing it twice has the same effect as doing it once |
| Dead-letter topic | Where records go when processing keeps failing |
| Schema | The agreed shape of an event |

## Later topics

| Term | Meaning |
|---|---|
| TLS / mTLS | Encryption where the server proves who it is / where both sides do |
| SASL | A way for a Kafka client to log in |
| ACL | Access control list: who may do what |
| Outbox | A database table that holds events until they are published |
| Saga | A multi-step business action with steps that undo earlier ones if a later one fails |
