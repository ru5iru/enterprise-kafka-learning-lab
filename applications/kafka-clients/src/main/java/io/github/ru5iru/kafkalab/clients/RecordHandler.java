package io.github.ru5iru.kafkalab.clients;

import org.apache.kafka.clients.consumer.ConsumerRecord;

/** The work done for one record. */
@FunctionalInterface
interface RecordHandler {
    void handle(ConsumerRecord<String, String> record) throws RecordRejectedException;
}
