package io.github.ru5iru.kafkalab.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.ru5iru.kafkalab.starter.learning.LearningObjectiveSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;

class ApplicationPropertiesTest {
    @Test
    void commandLineOverridesThePackagedObjective() {
        try (var context =
                new SpringApplication(LabStarterApplication.class)
                        .run(
                                "--spring.main.web-application-type=none",
                                "--lab.starter.learning-objective=Synthetic CLI objective")) {
            assertEquals(
                    "Synthetic CLI objective",
                    context.getBean(LearningObjectiveSource.class).objective());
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
        var cause = assertInstanceOf(BindValidationException.class, failure.getMostSpecificCause());
        assertTrue(cause.getMessage().contains("learningObjective"));
    }
}
