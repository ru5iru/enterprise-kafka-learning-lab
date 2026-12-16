package io.github.ru5iru.kafkalab.springkafka;

/** What is stored in Kafka, as JSON, for each order. */
public record OrderEvent(String orderId, String customer, String item) {}
