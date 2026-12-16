package io.github.ru5iru.kafkalab.springkafka;

/** Sends an order and returns only when Kafka has confirmed it. */
public interface OrderSender {
    StoredOrder send(OrderRequest request) throws OrderNotStoredException;
}
