package io.github.ru5iru.kafkalab.springkafka;

import jakarta.validation.Valid;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** {@code POST /orders} stores an order in Kafka; {@code GET /orders} shows what was processed. */
@RestController
class OrderController {
    private static final Logger LOG = LoggerFactory.getLogger(OrderController.class);

    private final OrderSender sender;
    private final ProcessedOrders processed;

    OrderController(OrderSender sender, ProcessedOrders processed) {
        this.sender = sender;
        this.processed = processed;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    StoredOrder create(@Valid @RequestBody OrderRequest request) {
        return sender.send(request);
    }

    @GetMapping("/orders")
    List<ProcessedOrder> processed() {
        return processed.all();
    }

    /** The order could not be confirmed by Kafka: the service is not able to take it now. */
    @ExceptionHandler(OrderNotStoredException.class)
    ProblemDetail notStored(OrderNotStoredException failure) {
        LOG.warn("ORDER_NOT_STORED reason={}", failure.getCause().toString());
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
        problem.setTitle("Order not stored");
        problem.setDetail("Kafka did not confirm the order. Nothing was stored; try again later.");
        return problem;
    }
}
