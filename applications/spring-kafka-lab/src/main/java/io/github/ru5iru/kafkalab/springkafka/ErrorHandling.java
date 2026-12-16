package io.github.ru5iru.kafkalab.springkafka;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * What happens when the listener throws. Try again twice, 200 ms apart (three attempts in all),
 * then log the failure and move on. Spring's default is ten attempts with no pause. Spring Boot
 * finds this bean and gives it to the listener container.
 */
@Configuration
class ErrorHandling {
    @Bean
    DefaultErrorHandler listenerErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(200L, 2L));
    }
}
