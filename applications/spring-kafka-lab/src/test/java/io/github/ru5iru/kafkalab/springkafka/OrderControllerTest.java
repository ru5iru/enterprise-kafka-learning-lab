package io.github.ru5iru.kafkalab.springkafka;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.atomic.AtomicBoolean;

@WebMvcTest(OrderController.class)
@Import({OrderControllerTest.Fakes.class, ProcessedOrders.class})
class OrderControllerTest {
    private static final AtomicBoolean KAFKA_DOWN = new AtomicBoolean();

    /** A sender that never talks to Kafka, so these tests check only the HTTP behaviour. */
    @TestConfiguration
    static class Fakes {
        @Bean
        OrderSender sender() {
            return request -> {
                if (KAFKA_DOWN.get()) {
                    throw new OrderNotStoredException("down", new IllegalStateException("down"));
                }
                return new StoredOrder("id-1", "spring-orders", 2, 7L);
            };
        }
    }

    @Autowired private MockMvc mvc;

    private void postOrder(String json, int expectedStatus) throws Exception {
        mvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void returnsWhereKafkaStoredTheOrder() throws Exception {
        KAFKA_DOWN.set(false);
        mvc.perform(
                        post("/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"customer\":\"alice\",\"item\":\"book\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value("id-1"))
                .andExpect(jsonPath("$.partition").value(2))
                .andExpect(jsonPath("$.offset").value(7));
    }

    @Test
    void rejectsABlankCustomer() throws Exception {
        postOrder("{\"customer\":\" \",\"item\":\"book\"}", 400);
    }

    @Test
    void rejectsAMissingItem() throws Exception {
        postOrder("{\"customer\":\"alice\"}", 400);
    }

    @Test
    void rejectsAnItemThatIsTooLong() throws Exception {
        postOrder("{\"customer\":\"alice\",\"item\":\"" + "x".repeat(81) + "\"}", 400);
    }

    @Test
    void answers503WhenKafkaDoesNotConfirm() throws Exception {
        KAFKA_DOWN.set(true);
        try {
            mvc.perform(
                            post("/orders")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"customer\":\"alice\",\"item\":\"book\"}"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.title").value("Order not stored"));
        } finally {
            KAFKA_DOWN.set(false);
        }
    }

    @Test
    void listsNothingBeforeAnythingIsProcessed() throws Exception {
        mvc.perform(get("/orders")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }
}
