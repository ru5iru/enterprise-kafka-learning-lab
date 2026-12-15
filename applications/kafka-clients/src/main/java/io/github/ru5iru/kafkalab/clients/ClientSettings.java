package io.github.ru5iru.kafkalab.clients;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import java.util.Properties;

/** The settings of the producer and the consumer, with the reason for each one. */
final class ClientSettings {
    private ClientSettings() {}

    /** Where the broker listens for programs running on this computer (see kafka.yml). */
    static String bootstrapServers() {
        String fromEnvironment = System.getenv("KAFKA_BOOTSTRAP_SERVERS");
        return fromEnvironment == null || fromEnvironment.isBlank()
                ? "localhost:9094"
                : fromEnvironment;
    }

    static Properties producer(String bootstrapServers) {
        Properties settings = new Properties();
        settings.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        settings.put(ProducerConfig.CLIENT_ID_CONFIG, "lab-producer");
        settings.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        settings.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        // Wait until the broker has the record on every in-sync copy before calling it sent.
        settings.put(ProducerConfig.ACKS_CONFIG, "all");
        // A retry after a lost acknowledgement must not store the record twice.
        settings.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, "true");
        // Give up in seconds, not minutes, so a mistake shows up while you are watching.
        settings.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, "5000");
        settings.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, "5000");
        settings.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, "10000");
        return settings;
    }

    static Properties consumer(String bootstrapServers, String groupId) {
        Properties settings = new Properties();
        settings.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        settings.put(ConsumerConfig.CLIENT_ID_CONFIG, "lab-consumer");
        settings.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        settings.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        settings.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        // A group with no saved position starts at the oldest record, not the newest.
        settings.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        // We save the position ourselves, after the work is done (see RecordLoop).
        settings.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        return settings;
    }
}
