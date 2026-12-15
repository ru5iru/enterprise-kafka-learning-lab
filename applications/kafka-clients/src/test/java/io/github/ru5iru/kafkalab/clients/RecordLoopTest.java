package io.github.ru5iru.kafkalab.clients;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.MockConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

class RecordLoopTest {
    private static final String TOPIC = "orders";
    private static final TopicPartition PARTITION = new TopicPartition(TOPIC, 0);

    private MockConsumer<String, String> consumer;
    private final List<String> seen = new ArrayList<>();

    @BeforeEach
    void setUp() {
        consumer = new MockConsumer<>("earliest");
    }

    /** Makes the fake broker hand out these values on the first poll. */
    private void offer(String... values) {
        consumer.schedulePollTask(() -> {
            consumer.rebalance(List.of(PARTITION));
            consumer.updateBeginningOffsets(Map.of(PARTITION, 0L));
            long offset = 0;
            for (String value : values) {
                consumer.addRecord(new ConsumerRecord<>(TOPIC, 0, offset++, "k", value));
            }
        });
    }

    private OffsetAndMetadata saved() {
        return consumer.committed(Set.of(PARTITION)).get(PARTITION);
    }

    @Test
    void savesThePositionAfterTheWorkIsDone() {
        offer("a", "b", "c");
        RecordLoop loop = new RecordLoop(consumer, record -> seen.add(record.value()), true);

        loop.run(TOPIC, 100, 1);

        assertEquals(List.of("a", "b", "c"), seen);
        assertEquals(3, loop.handled());
        assertEquals(3, saved().offset());
    }

    @Test
    void doesNotSaveThePositionWhenAskedNotTo() {
        offer("a", "b");
        RecordLoop loop = new RecordLoop(consumer, record -> seen.add(record.value()), false);

        loop.run(TOPIC, 100, 1);

        assertEquals(2, loop.handled());
        assertNull(saved());
    }

    @Test
    void skipsARejectedRecordAndKeepsGoing() {
        offer("a", "poison", "c");
        RecordLoop loop =
                new RecordLoop(
                        consumer,
                        record -> {
                            if ("poison".equals(record.value())) {
                                throw new RecordRejectedException("bad");
                            }
                            seen.add(record.value());
                        },
                        true);

        loop.run(TOPIC, 100, 1);

        assertEquals(List.of("a", "c"), seen);
        assertEquals(2, loop.handled());
        assertEquals(1, loop.rejected());
        assertEquals(3, saved().offset());
    }

    @Test
    void leavesTheLoopWhenStopIsCalled() {
        offer("a");
        RecordLoop loop = new RecordLoop(consumer, record -> seen.add(record.value()), true);
        consumer.schedulePollTask(loop::stop);

        loop.run(TOPIC, 100, 1000);

        assertEquals(List.of("a"), seen);
    }
}
