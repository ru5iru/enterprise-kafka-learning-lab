package io.github.ru5iru.kafkalab.springkafka;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Sends orders with {@link KafkaTemplate}. The template is Spring's wrapper around the producer
 * from the plain-Java lesson; {@code send} still returns before the broker has answered, so we wait
 * for the answer here.
 */
@Component
class KafkaOrderSender implements OrderSender {
    private static final long WAIT_SECONDS = 8;

    private final KafkaTemplate<String, String> template;
    private final JsonMapper json;
    private final Counter stored;
    private final Counter notStored;

    KafkaOrderSender(
            KafkaTemplate<String, String> template, JsonMapper json, MeterRegistry meters) {
        this.template = template;
        this.json = json;
        this.stored = meters.counter("orders.stored");
        this.notStored = meters.counter("orders.not_stored");
    }

    @Override
    public StoredOrder send(OrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        String value =
                json.writeValueAsString(
                        new OrderEvent(orderId, request.customer(), request.item()));
        try {
            SendResult<String, String> result =
                    template.send(OrderTopics.ORDERS, request.customer(), value)
                            .get(WAIT_SECONDS, TimeUnit.SECONDS);
            stored.increment();
            return new StoredOrder(
                    orderId,
                    result.getRecordMetadata().topic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
        } catch (ExecutionException
                | TimeoutException
                | org.apache.kafka.common.KafkaException
                | org.springframework.kafka.KafkaException failure) {
            notStored.increment();
            // Two ways to fail: the answer arrives as an error (ExecutionException), or the client
            // refuses at once because it cannot reach the broker in time (the Kafka exceptions).
            throw new OrderNotStoredException("Kafka did not confirm the order", failure);
        } catch (InterruptedException interrupted) {
            notStored.increment();
            Thread.currentThread().interrupt();
            throw new OrderNotStoredException("Interrupted while waiting for Kafka", interrupted);
        }
    }
}
