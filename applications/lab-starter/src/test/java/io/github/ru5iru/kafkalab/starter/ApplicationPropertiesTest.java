package io.github.ru5iru.kafkalab.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.ru5iru.kafkalab.starter.learning.LearningGuide;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.boot.SpringApplication;

class ApplicationPropertiesTest {
    @Test
    void commandLineOverridesThePackagedObjective() {
        try (var context =
                new SpringApplication(LabStarterApplication.class)
                        .run(
                                "--spring.main.web-application-type=none",
                                "--lab.starter.learning-objective=Synthetic CLI objective")) {
            assertEquals(
                    "Synthetic CLI objective", context.getBean(LearningGuide.class).objective());
        }
    }

    @Test
    void rejectsABlankObjectiveDuringStartup() {
        var failure =
                assertThrows(
                        BeanCreationException.class,
                        () ->
                                new SpringApplication(LabStarterApplication.class)
                                        .run(
                                                "--spring.main.web-application-type=none",
                                                "--lab.starter.learning-objective="));

        assertInvalidObjective(failure);
    }

    @Test
    void rejectsAMissingObjectiveWhenDefaultConfigIsReplaced() {
        var failure =
                assertThrows(
                        BeanCreationException.class,
                        () ->
                                new SpringApplication(LabStarterApplication.class)
                                        .run(
                                                "--spring.main.web-application-type=none",
                                                "--spring.config.location=optional:classpath:/p217-absent.properties"));

        assertInvalidObjective(failure);
    }

    private static void assertInvalidObjective(BeanCreationException failure) {
        var cause =
                assertInstanceOf(IllegalArgumentException.class, failure.getMostSpecificCause());
        assertEquals("lab.starter.learning-objective must not be blank", cause.getMessage());
    }
}
