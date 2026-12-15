# The Java you need for Kafka

- **Before this:** [setup](../SETUP.md)
- **Afterwards you can:** read the Java used in this project's Kafka code
- **Plan task:** 6

Four small programs in `exercises/java/`. For each: read the code, **guess the output**, run it,
then change something and run it again. Java can run a single file without building it.

## 1. Records: data that does not change

**Why it matters:** an event is a fact that already happened. Nobody should be able to edit it.

A `record` is a short class for holding values. It gives you a readable printout and compares by
content.

**Do:** `bash scripts/wsl/lab.sh java exercises/java/Records.java`

**Expect:**

```text
basket: [book, pen]
order:  Order[id=order-1, items=[book]]
equal:  true
cannot change the order
```

**Why:** `List.copyOf` took a private, unchangeable copy. Adding to the basket afterwards did not
touch the order.

**Try:** delete the line `items = List.copyOf(items);`. The order now changes when the basket does,
and the last message disappears.

## 2. Exceptions: what is worth retrying

**Why it matters:** a Kafka server can be unreachable for a moment, or a message can be broken
forever. Only the first is worth trying again.

An **exception** reports that something went wrong. A **checked** exception must be handled or
declared, or the code does not compile. An **unchecked** one does not have that rule.

**Do:** `bash scripts/wsl/lab.sh java exercises/java/Exceptions.java`

**Expect:**

```text
retry: no answer on attempt 1
retry: no answer on attempt 2
sent on attempt 3
bad input, retrying would not help
```

**Why:** the pretend server fails twice, then works. The loop allows five tries, never endless ones.

**Try:** change `attempts < 3` to `attempts < 10`. It retries five times and gives up silently. A
real program must record what it could not send.

## 3. Streams: working through a list of events

A **stream** is a chain of steps over a collection: filter, convert, group.

**Do:** `bash scripts/wsl/lab.sh java exercises/java/Streams.java`

**Expect:**

```text
paid orders: [order-1]
history:     {order-1=[Created, Paid], order-2=[Created]}
```

**Why:** `filter` keeps matching events, `map` takes the order number, and `groupingBy` collects each
order's events in the order they arrived. Kafka keeps that kind of order within a partition.

**Try:** add `new Event("order-2", "Paid")` and guess both lines first.

## 4. Threads: not waiting

**Why it matters:** sending to Kafka takes time. The producer does not make you wait.

A **thread** is one line of work. A **pool** is a few threads ready to take jobs. A
`CompletableFuture` is a result that will arrive later.

**Do:** `bash scripts/wsl/lab.sh java exercises/java/Threads.java`

**Expect:**

```text
asked to send, not waiting
stored order-1
pool closed
```

**Why:** the send takes 200 milliseconds on another thread, so the main thread prints first.
`join` waits for the result. Without it you could not be sure it had happened.

**Try:** move `printed.join();` above the "not waiting" line. The first two lines swap.

## Check yourself

1. Why should an event not be changeable?

<details><summary>Answer</summary>

It records something that happened. If code can edit it, different parts of the program can see
different versions of the same fact.

</details>

2. Would you retry a message that is not valid JSON?

<details><summary>Answer</summary>

No. It will fail the same way every time. Set it aside and record why.

</details>

3. You start a send and the program exits at once. Was the message stored?

<details><summary>Answer</summary>

You cannot know. You must wait for the result.

</details>

**Exercise:** in `Threads.java`, send two orders at the same time and wait for both with
`CompletableFuture.allOf`. Should it take about 200 or 400 milliseconds?

<details><summary>Answer</summary>

About 200: the pool has two threads, so both run at once.

</details>
