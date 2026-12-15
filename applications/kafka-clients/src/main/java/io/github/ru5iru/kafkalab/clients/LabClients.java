package io.github.ru5iru.kafkalab.clients;

import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

/** Command line for the lesson: send records, or read them. */
public final class LabClients {
    private static final Logger LOG = LoggerFactory.getLogger(LabClients.class);
    private static final String USAGE =
            """
            Usage:
              produce <topic> <count> [--bad-broker]
              consume <topic> <group> <maxRecords> [--no-commit] [--idle-seconds N]
            """;

    private LabClients() {}

    public static void main(String[] args) throws InterruptedException {
        boolean enough =
                args.length >= 3
                        && ("produce".equals(args[0])
                                || (args[0].equals("consume") && args.length >= 4));
        if (!enough) {
            System.err.print(USAGE);
            System.exit(64);
        }
        String bootstrap = ClientSettings.bootstrapServers();
        if (Arrays.asList(args).contains("--bad-broker")) {
            bootstrap = "localhost:9";
        }
        int exitCode =
                switch (args[0]) {
                    case "produce" -> produce(bootstrap, args[1], Integer.parseInt(args[2]));
                    case "consume" -> consume(bootstrap, args);
                    default -> {
                        System.err.print(USAGE);
                        yield 64;
                    }
                };
        if (exitCode != 0) {
            // Not called after a normal run: System.exit would wait for the shutdown hook that
            // is waiting for this thread.
            System.exit(exitCode);
        }
    }

    private static int produce(String bootstrap, String topic, int count) {
        String[] customers = {"alice", "bob", "carol"};
        OrderProducer producer =
                new OrderProducer(new KafkaProducer<>(ClientSettings.producer(bootstrap)));
        try {
            for (int number = 1; number <= count; number++) {
                String key = customers[number % customers.length];
                producer.send(topic, key, "order-" + number);
            }
        } finally {
            // Closing waits for the answers to records still on their way.
            producer.close();
        }
        LOG.info("acknowledged={} failed={}", producer.acknowledged(), producer.failed());
        // A failure must be visible to whoever started the program, so the exit code says it.
        return producer.failed() == 0 ? 0 : 1;
    }

    private static int consume(String bootstrap, String[] args) throws InterruptedException {
        String topic = args[1];
        String group = args[2];
        int maxRecords = Integer.parseInt(args[3]);
        boolean commit = !Arrays.asList(args).contains("--no-commit");
        int idleSeconds = 5;
        int flag = Arrays.asList(args).indexOf("--idle-seconds");
        if (flag >= 0) {
            idleSeconds = Integer.parseInt(args[flag + 1]);
        }
        RecordHandler handler =
                record -> {
                    if ("poison".equals(record.value())) {
                        throw new RecordRejectedException("value is poison");
                    }
                    LOG.info(
                            "read {}-{} offset {} key={} value={}",
                            record.topic(),
                            record.partition(),
                            record.offset(),
                            record.key(),
                            record.value());
                };
        try (KafkaConsumer<String, String> consumer =
                new KafkaConsumer<>(ClientSettings.consumer(bootstrap, group))) {
            RecordLoop loop = new RecordLoop(consumer, handler, commit);
            Thread main = Thread.currentThread();
            // Ctrl+C or a stop signal: ask the loop to leave, then wait for it to close the
            // consumer. Without the wait the program could end with the group still waiting.
            Thread hook =
                    new Thread(() -> {
                        if (!main.isAlive()) {
                            return;
                        }
                        LOG.info("shutdown signal received");
                        loop.stop();
                        try {
                            main.join(10_000);
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                        }
                    });
            Runtime.getRuntime().addShutdownHook(hook);
            loop.run(topic, maxRecords, idleSeconds);
            LOG.info("handled={} skipped={}", loop.handled(), loop.rejected());
        }
        LOG.info("consumer closed");
        return 0;
    }
}
