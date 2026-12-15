package io.github.ru5iru.kafkalab.clients;

/** A handler throws this when one record cannot be processed but the next ones still can. */
final class RecordRejectedException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    RecordRejectedException(String message) {
        super(message);
    }
}
