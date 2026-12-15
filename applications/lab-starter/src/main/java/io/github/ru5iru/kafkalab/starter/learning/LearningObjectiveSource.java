package io.github.ru5iru.kafkalab.starter.learning;

/**
 * Where the learning objective comes from. The controller depends on this interface, so a test can
 * supply its own value without touching configuration.
 */
@FunctionalInterface
public interface LearningObjectiveSource {
    String objective();
}
