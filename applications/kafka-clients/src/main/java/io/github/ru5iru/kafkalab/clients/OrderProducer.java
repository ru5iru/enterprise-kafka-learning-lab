package io.github.ru5iru.kafkalab.clients;

import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.KafkaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sends records and counts which ones the broker really acknowledged.
 *
 * <p>{@code send} only hands the record to the client, which sends it in the background. The
 * outcome arrives later, in the callback. That is why a program that ignores the callback can
 * "succeed" while nothing was stored.
 */
final class OrderProducer implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(OrderProducer.class);

    private final Producer<String, String> producer;
    private final AtomicInteger acknowledged = new AtomicInteger();
    private final AtomicInteger failed = new AtomicInteger();

    OrderProducer(Producer<String, String> producer) {
        this.producer = producer;
    }

    void send(String topic, String key, String value) {
        try {
            producer.send(
                    new ProducerRecord<>(topic, key, value),
                    (metadata, error) -> {
                        if (error == null) {
                            acknowledged.incrementAndGet();
                            LOG.info(
                                    "stored {}-{} offset {} key={}",
                                    metadata.topic(),
                                    metadata.partition(),
                                    metadata.offset(),
                                    key);
                        } else {
                            failed.incrementAndGet();
                            LOG.error("NOT stored key={} reason={}", key, error.toString());
                        }
                    });
        } catch (KafkaException error) {
            // The client can also refuse a record immediately, for example when it cannot
            // learn the topic's details in time.
            failed.incrementAndGet();
            LOG.error("NOT stored key={} reason={}", key, error.toString());
        }
    }

    int acknowledged() {
        return acknowledged.get();
    }

    int failed() {
        return failed.get();
    }

    /** Waits for records still on their way (up to ten seconds), then closes the client. */
    @Override
    public void close() {
        producer.close(Duration.ofSeconds(10));
    }
}
