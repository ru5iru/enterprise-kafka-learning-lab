package io.github.ru5iru.kafkalab.starter;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.ru5iru.kafkalab.starter.learning.LearningObjectiveSource;
import io.github.ru5iru.kafkalab.starter.learning.StarterProperties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

class EnvironmentProfilesTest {
    private static final String LOCAL =
            "Practice native Kafka client foundations in the local lab.";
    private static final String CI = "Verify repeatable Kafka learning experiments in CI.";

    @Test
    void localProfileOverridesOnlyTheLearningObjective() {
        assertConfiguration(LOCAL, new String[] {"local"}, "--spring.profiles.active=local");
    }

    @Test
    void ciProfileOverridesOnlyTheLearningObjective() {
        assertConfiguration(CI, new String[] {"ci"}, "--spring.profiles.active=ci");
    }

    @Test
    void lastListedProfileWinsForConflictingPackagedValues() {
        assertConfiguration(CI, new String[] {"local", "ci"}, "--spring.profiles.active=local,ci");
        assertConfiguration(
                LOCAL, new String[] {"ci", "local"}, "--spring.profiles.active=ci,local");
    }

    @Test
    void commandLineValueOverridesTheSelectedProfile() {
        assertConfiguration(
                "Synthetic profile override",
                new String[] {"ci"},
                "--spring.profiles.active=ci",
                "--lab.starter.learning-objective=Synthetic profile override");
    }

    @Test
    void unknownValidProfileUsesBaseConfigurationWithoutFailing() {
        assertConfiguration(
                "Learn native Kafka clients before Spring Kafka.",
                new String[] {"locla"},
                "--spring.profiles.active=locla");
    }

    @Test
    void rejectsAMalformedProfileNameBeforeStartup() {
        var failure =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                new SpringApplication(LabStarterApplication.class)
                                        .run(
                                                "--spring.main.web-application-type=none",
                                                "--spring.profiles.active=invalid/profile"));
        assertTrue(failure.getMessage().contains("spring.profiles.active"));
        var cause = assertInstanceOf(IllegalStateException.class, failure.getCause());
        assertTrue(cause.getMessage().contains("invalid/profile"));
    }

    private static SpringApplication nonWebApplication() {
        var application = new SpringApplication(LabStarterApplication.class);
        application.setWebApplicationType(org.springframework.boot.WebApplicationType.NONE);
        return application;
    }

    private static void assertConfiguration(String objective, String[] profiles, String... args) {
        try (var context = nonWebApplication().run(args)) {
            assertArrayEquals(profiles, context.getEnvironment().getActiveProfiles());
            assertEquals(
                    "kafka-lab-starter",
                    context.getEnvironment().getProperty("spring.application.name"));
            assertEquals(objective, context.getBean(StarterProperties.class).learningObjective());
            assertEquals(objective, context.getBean(LearningObjectiveSource.class).objective());
        }
    }
}
