package io.github.ru5iru.kafkalab.springkafka;

/** An order the listener has finished with, and where it was read from. */
public record ProcessedOrder(String orderId, int partition, long offset) {}
