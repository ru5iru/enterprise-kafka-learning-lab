package io.github.ru5iru.kafkalab.starter.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class LearningGuideWiringTest {
    @Test
    void rejectsAMissingObjectiveSourceDuringRefresh() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(LearningGuide.class);

            var failure = assertThrows(UnsatisfiedDependencyException.class, context::refresh);

            assertEquals(
                    NoSuchBeanDefinitionException.class, failure.getMostSpecificCause().getClass());
        }
    }

    @Test
    void rejectsAmbiguousObjectiveSourcesDuringRefresh() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(LearningGuide.class);
            context.registerBean(
                    "firstObjective", LearningObjectiveSource.class, () -> () -> "First");
            context.registerBean(
                    "secondObjective", LearningObjectiveSource.class, () -> () -> "Second");

            var failure = assertThrows(UnsatisfiedDependencyException.class, context::refresh);

            assertInstanceOf(NoUniqueBeanDefinitionException.class, failure.getMostSpecificCause());
        }
    }
}
