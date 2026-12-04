package io.github.ru5iru.kafkalab.starter.http;

import io.github.ru5iru.kafkalab.starter.learning.LearningGuide;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@RestController
public final class LearningObjectiveController {
    private final LearningGuide guide;

    public LearningObjectiveController(LearningGuide guide) {
        this.guide = Objects.requireNonNull(guide, "guide");
    }

    @GetMapping(value = "/api/learning-objective", produces = MediaType.APPLICATION_JSON_VALUE)
    public LearningObjectiveResponse learningObjective() {
        return new LearningObjectiveResponse(guide.objective());
    }

    public record LearningObjectiveResponse(String objective) {}
}
