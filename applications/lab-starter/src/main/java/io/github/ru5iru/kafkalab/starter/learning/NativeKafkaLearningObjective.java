package io.github.ru5iru.kafkalab.starter.learning;

import org.springframework.stereotype.Component;

@Component
public final class NativeKafkaLearningObjective implements LearningObjectiveSource {
    @Override
    public String objective() {
        return "Learn native Kafka clients before Spring Kafka.";
    }
}
