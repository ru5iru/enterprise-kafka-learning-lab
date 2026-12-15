# Start here

You are going to learn Apache Kafka by building a small online shop, one step at a time.

## What you will build

Four small programs (services) that tell each other what happened by sending **events** through
Kafka. An event is a short record of a fact, such as "an order was created".

```mermaid
flowchart LR
  You((You)) -->|create an order| Order[Order service]
  Order -->|OrderCreated| Kafka[(Kafka)]
  Kafka --> Payment[Payment service]
  Kafka --> Inventory[Inventory service]
  Payment -->|PaymentCompleted| Kafka
  Inventory -->|InventoryUpdated| Kafka
  Kafka --> Notification[Notification service]
```

Order does not call Payment or Inventory itself. It only announces what happened, and whoever cares
reacts. Learning why that helps, and what it costs, is the point of this project.

## Where you are

Today there is **one small web application and no Kafka**. It is there so you can learn how a Spring
Boot program starts, receives a request and is tested, before Kafka adds more moving parts.

## How to study

1. [Set up your computer](SETUP.md).
2. Open the [learning plan](roadmap/PLAN.md) and take the first task not ticked **Learned**.
3. Read its [lesson](lessons/README.md) and **do the activities**. Guess what will happen before you
   run each command.
4. Answer the questions at the end without looking. Then tick **Learned**.

When a word is unfamiliar, check the [glossary](GLOSSARY.md).
