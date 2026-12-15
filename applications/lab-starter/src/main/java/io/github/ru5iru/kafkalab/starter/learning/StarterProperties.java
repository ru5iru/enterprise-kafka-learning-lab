package io.github.ru5iru.kafkalab.starter.learning;

import jakarta.validation.constraints.NotBlank;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Settings under {@code lab.starter}. The application refuses to start if one is invalid. */
@Validated
@ConfigurationProperties(prefix = "lab.starter")
public record StarterProperties(@NotBlank String learningObjective) {}
