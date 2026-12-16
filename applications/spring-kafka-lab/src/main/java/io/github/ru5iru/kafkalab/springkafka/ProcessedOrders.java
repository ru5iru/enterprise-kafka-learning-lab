package io.github.ru5iru.kafkalab.springkafka;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** The last orders the listener processed. Kept in memory only: a restart empties it. */
@Component
public class ProcessedOrders {
    private static final int LIMIT = 100;

    private final List<ProcessedOrder> orders = new ArrayList<>();

    public synchronized void add(ProcessedOrder order) {
        orders.add(order);
        if (orders.size() > LIMIT) {
            orders.remove(0);
        }
    }

    public synchronized List<ProcessedOrder> all() {
        return List.copyOf(orders);
    }
}
