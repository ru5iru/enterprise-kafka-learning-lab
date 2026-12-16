package io.github.ru5iru.kafkalab.springkafka;

import jakarta.annotation.PreDestroy;

import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Reports whether the broker answers within two seconds. Appears as "kafka" in /actuator/health.
 */
@Component("kafka")
class KafkaHealthIndicator implements HealthIndicator {
    private static final long WAIT_MILLIS = 2000;

    private final Admin admin;

    KafkaHealthIndicator(KafkaAdmin kafkaAdmin) {
        Map<String, Object> settings = new HashMap<>(kafkaAdmin.getConfigurationProperties());
        settings.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, (int) WAIT_MILLIS);
        settings.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, (int) WAIT_MILLIS);
        this.admin = Admin.create(settings);
    }

    @Override
    public Health health() {
        try {
            int brokers =
                    admin.describeCluster().nodes().get(WAIT_MILLIS, TimeUnit.MILLISECONDS).size();
            return Health.up().withDetail("brokers", brokers).build();
        } catch (ExecutionException | TimeoutException failure) {
            return Health.down().withDetail("reason", "broker did not answer in time").build();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return Health.down().withDetail("reason", "interrupted").build();
        }
    }

    @PreDestroy
    void close() {
        admin.close();
    }
}
