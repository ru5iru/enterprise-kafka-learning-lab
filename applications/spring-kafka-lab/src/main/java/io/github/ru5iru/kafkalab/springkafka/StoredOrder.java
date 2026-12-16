package io.github.ru5iru.kafkalab.springkafka;

/** Where Kafka stored an order: the answer the client gets back. */
public record StoredOrder(String orderId, String topic, int partition, long offset) {}
