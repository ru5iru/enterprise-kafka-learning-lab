package io.github.ru5iru.kafkalab.springkafka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** An order endpoint that sends to Kafka, and a listener that reads from it. */
@SpringBootApplication
public class SpringKafkaLabApplication {
    public static void main(String[] args) {
        SpringApplication.run(SpringKafkaLabApplication.class, args);
    }
}
