package io.github.ru5iru.kafkalab.springkafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** The topic this application uses. Spring creates it at startup if it does not exist. */
@Configuration
class OrderTopics {
    static final String ORDERS = "spring-orders";

    @Bean
    NewTopic ordersTopic() {
        return TopicBuilder.name(ORDERS).partitions(3).replicas(1).build();
    }
}
