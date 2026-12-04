package io.github.ru5iru.kafkalab.starter.learning;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "lab.starter")
public record StarterProperties(String learningObjective) {
    public StarterProperties {
        if (learningObjective == null || learningObjective.isBlank()) {
            throw new IllegalArgumentException("lab.starter.learning-objective must not be blank");
        }
    }
}
