package io.github.ru5iru.kafkalab.clients;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.kafka.clients.producer.MockProducer;
import org.apache.kafka.clients.producer.Partitioner;
import org.apache.kafka.common.Cluster;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;

import java.util.Map;

class OrderProducerTest {
    /** A stand-in for the broker: every record goes to partition 0. */
    private static final class FirstPartition implements Partitioner {
        @Override
        public int partition(
                String topic,
                Object key,
                byte[] keyBytes,
                Object value,
                byte[] valueBytes,
                Cluster cluster) {
            return 0;
        }

        @Override
        public void close() {}

        @Override
        public void configure(Map<String, ?> configs) {}
    }

    private static MockProducer<String, String> newMock(boolean autoComplete) {
        return new MockProducer<>(
                autoComplete, new FirstPartition(), new StringSerializer(), new StringSerializer());
    }

    @Test
    void countsRecordsTheBrokerAcknowledged() {
        MockProducer<String, String> client = newMock(true);
        try (OrderProducer producer = new OrderProducer(client)) {
            producer.send("orders", "alice", "order-1");
            producer.send("orders", "bob", "order-2");

            assertEquals(2, producer.acknowledged());
            assertEquals(0, producer.failed());
        }
        assertEquals(2, client.history().size());
        assertEquals("alice", client.history().get(0).key());
        assertEquals("order-1", client.history().get(0).value());
    }

    @Test
    void countsARecordTheBrokerRefused() {
        MockProducer<String, String> client = newMock(false);
        try (OrderProducer producer = new OrderProducer(client)) {
            producer.send("orders", "alice", "order-1");
            producer.send("orders", "bob", "order-2");
            client.completeNext();
            client.errorNext(new KafkaException("broker said no"));

            assertEquals(1, producer.acknowledged());
            assertEquals(1, producer.failed());
        }
    }

    @Test
    void countsARecordTheClientRefusedImmediately() {
        MockProducer<String, String> client = newMock(true);
        client.sendException = new KafkaException("cannot send");
        try (OrderProducer producer = new OrderProducer(client)) {
            producer.send("orders", "alice", "order-1");

            assertEquals(0, producer.acknowledged());
            assertEquals(1, producer.failed());
        }
    }
}
