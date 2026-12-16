package io.github.ru5iru.kafkalab.springkafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

/**
 * Reads orders. Spring runs the poll loop, calls this method for each record, saves the position
 * after the method returns, and closes the consumer on shutdown: what {@code RecordLoop} did by
 * hand in the plain-Java lesson.
 */
@Component
class OrderListener {
    private static final Logger LOG = LoggerFactory.getLogger(OrderListener.class);

    private final JsonMapper json;
    private final ProcessedOrders processed;

    OrderListener(JsonMapper json, ProcessedOrders processed) {
        this.json = json;
        this.processed = processed;
    }

    @KafkaListener(topics = OrderTopics.ORDERS)
    void onOrder(ConsumerRecord<String, String> record) {
        OrderEvent event = json.readValue(record.value(), OrderEvent.class);
        if ("poison".equals(event.customer())) {
            throw new IllegalArgumentException("order " + event.orderId() + " cannot be processed");
        }
        processed.add(new ProcessedOrder(event.orderId(), record.partition(), record.offset()));
        LOG.info(
                "processed order {} from {}-{} offset {}",
                event.orderId(),
                record.topic(),
                record.partition(),
                record.offset());
    }
}
