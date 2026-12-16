package io.github.ru5iru.kafkalab.springkafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The whole flow against a real Kafka broker. {@code @EmbeddedKafka} starts one inside this test
 * (no Docker needed) and points {@code spring.kafka.bootstrap-servers} at it.
 */
@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 3, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class OrderFlowTest {
    @Autowired private MockMvc mvc;
    @Autowired private ProcessedOrders processed;
    @Autowired private JsonMapper json;

    private StoredOrder place(String customer) throws Exception {
        String body = "{\"customer\":\"" + customer + "\",\"item\":\"book\"}";
        String response =
                mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return json.readValue(response, StoredOrder.class);
    }

    private boolean wasProcessed(StoredOrder stored) {
        return processed.all().stream().anyMatch(o -> o.orderId().equals(stored.orderId()));
    }

    private static void waitFor(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("condition not met within 30 seconds");
            }
            Thread.sleep(100);
        }
    }

    @Test
    void anOrderSentThroughHttpIsReadByTheListener() throws Exception {
        StoredOrder stored = place("alice");

        waitFor(() -> wasProcessed(stored));

        ProcessedOrder seen =
                processed.all().stream()
                        .filter(o -> o.orderId().equals(stored.orderId()))
                        .findFirst()
                        .orElseThrow();
        assertEquals(stored.partition(), seen.partition());
        assertEquals(stored.offset(), seen.offset());
    }

    @Test
    void ordersOfOneCustomerStayInOnePartitionAndInOrder() throws Exception {
        StoredOrder first = place("bob");
        StoredOrder second = place("bob");
        StoredOrder third = place("bob");

        assertEquals(first.partition(), second.partition());
        assertEquals(first.partition(), third.partition());
        assertTrue(first.offset() < second.offset());
        assertTrue(second.offset() < third.offset());
        waitFor(() -> wasProcessed(third));
    }

    @Test
    void anOrderThatCannotBeProcessedIsSkippedAndTheNextOneIsStillRead() throws Exception {
        StoredOrder bad = place("poison");
        StoredOrder good = place("carol");

        waitFor(() -> wasProcessed(good));

        List<ProcessedOrder> all = processed.all();
        assertFalse(all.stream().anyMatch(o -> o.orderId().equals(bad.orderId())));
    }
}
