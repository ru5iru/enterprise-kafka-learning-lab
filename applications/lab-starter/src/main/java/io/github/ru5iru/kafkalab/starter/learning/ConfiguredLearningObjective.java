package io.github.ru5iru.kafkalab.starter.learning;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class ConfiguredLearningObjective implements LearningObjectiveSource {
    private final StarterProperties properties;

    public ConfiguredLearningObjective(StarterProperties properties) {
        this.properties = Objects.requireNonNull(properties, "properties");
    }

    @Override
    public String objective() {
        return properties.learningObjective();
    }
}
