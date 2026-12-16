package io.github.ru5iru.kafkalab.springkafka;

/** Kafka did not confirm that the order was stored. */
public final class OrderNotStoredException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public OrderNotStoredException(String message, Throwable cause) {
        super(message, cause);
    }
}
