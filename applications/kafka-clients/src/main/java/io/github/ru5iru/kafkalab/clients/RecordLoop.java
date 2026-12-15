package io.github.ru5iru.kafkalab.clients;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.errors.WakeupException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

/**
 * Reads records, does the work, and only then saves the position.
 *
 * <p>Saving the position after the work gives "at least once": if the program stops between the
 * work and the save, the records are delivered again. Saving before the work would give "at most
 * once": a crash could lose them.
 */
final class RecordLoop {
    private static final Logger LOG = LoggerFactory.getLogger(RecordLoop.class);
    private static final Duration POLL_TIMEOUT = Duration.ofSeconds(1);

    private final Consumer<String, String> consumer;
    private final RecordHandler handler;
    private final boolean savePosition;
    private int handled;
    private int rejected;

    RecordLoop(Consumer<String, String> consumer, RecordHandler handler, boolean savePosition) {
        this.consumer = consumer;
        this.handler = handler;
        this.savePosition = savePosition;
    }

    /**
     * Runs until {@code maxRecords} are read, nothing arrives for {@code idlePolls} polls in a row,
     * or {@link #stop()} is called. The caller owns and closes the consumer.
     */
    void run(String topic, int maxRecords, int idlePolls) {
        consumer.subscribe(List.of(topic));
        int idle = 0;
        try {
            while (handled + rejected < maxRecords && idle < idlePolls) {
                ConsumerRecords<String, String> records = consumer.poll(POLL_TIMEOUT);
                if (records.isEmpty()) {
                    idle++;
                    continue;
                }
                idle = 0;
                for (ConsumerRecord<String, String> record : records) {
                    process(record);
                }
                if (savePosition) {
                    consumer.commitSync();
                }
            }
        } catch (WakeupException stopRequested) {
            LOG.info("stop requested, leaving the loop");
        }
    }

    private void process(ConsumerRecord<String, String> record) {
        try {
            handler.handle(record);
            handled++;
        } catch (RecordRejectedException problem) {
            // Skipping keeps one bad record from blocking all the others, but the record is lost
            // to this consumer. A later task sends such records to a dead-letter topic instead.
            rejected++;
            LOG.warn(
                    "skipped {}-{} offset {}: {}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    problem.getMessage());
        }
    }

    /** Can be called from another thread, for example a shutdown hook. */
    void stop() {
        consumer.wakeup();
    }

    int handled() {
        return handled;
    }

    int rejected() {
        return rejected;
    }
}
