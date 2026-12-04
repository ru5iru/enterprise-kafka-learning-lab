package io.github.ru5iru.kafkalab.starter.learning;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public final class LearningGuide {
    private final LearningObjectiveSource objectiveSource;

    public LearningGuide(LearningObjectiveSource objectiveSource) {
        this.objectiveSource = Objects.requireNonNull(objectiveSource, "objectiveSource");
    }

    public String objective() {
        return objectiveSource.objective();
    }
}
