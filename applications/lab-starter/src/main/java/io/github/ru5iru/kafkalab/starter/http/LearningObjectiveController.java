package io.github.ru5iru.kafkalab.starter.http;

import io.github.ru5iru.kafkalab.starter.learning.LearningObjectiveSource;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@RestController
public final class LearningObjectiveController {
    private final LearningObjectiveSource source;

    public LearningObjectiveController(LearningObjectiveSource source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    @GetMapping(value = "/api/learning-objective", produces = MediaType.APPLICATION_JSON_VALUE)
    public LearningObjectiveResponse learningObjective() {
        return new LearningObjectiveResponse(source.objective());
    }

    public record LearningObjectiveResponse(String objective) {}

    @PostMapping(
            value = "/api/learning-objective/preview",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public LearningObjectiveResponse preview(@Valid @RequestBody LearningObjectiveRequest request) {
        return new LearningObjectiveResponse(request.objective());
    }

    public record LearningObjectiveRequest(@NotBlank @Size(max = 160) String objective) {}
}
