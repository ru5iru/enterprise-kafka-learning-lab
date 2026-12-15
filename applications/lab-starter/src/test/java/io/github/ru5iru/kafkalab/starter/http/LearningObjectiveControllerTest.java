package io.github.ru5iru.kafkalab.starter.http;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.ru5iru.kafkalab.starter.learning.LearningObjectiveSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests only the web layer: no real server and no real configuration value. MockMvc sends requests
 * straight into Spring MVC.
 */
@WebMvcTest(LearningObjectiveController.class)
@Import(LearningObjectiveControllerTest.FixedObjective.class)
class LearningObjectiveControllerTest {
    private static final String PREVIEW = "/api/learning-objective/preview";

    @Autowired private MockMvc mvc;

    @TestConfiguration
    static class FixedObjective {
        @Bean
        LearningObjectiveSource source() {
            return () -> "Objective supplied by the test";
        }
    }

    @Test
    void returnsTheObjectiveFromItsSource() throws Exception {
        mvc.perform(get("/api/learning-objective"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"objective\":\"Objective supplied by the test\"}"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 160})
    void acceptsTextWithinTheLengthLimit(int length) throws Exception {
        var text = "x".repeat(length);
        mvc.perform(
                        post(PREVIEW)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"objective\":\"" + text + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objective").value(text));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"objective\":null}",
                "{\"objective\":\"\"}",
                "{\"objective\":\"  \"}"
            })
    void rejectsAMissingOrBlankObjective(String body) throws Exception {
        mvc.perform(post(PREVIEW).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void rejectsTextOverTheLengthLimit() throws Exception {
        mvc.perform(
                        post(PREVIEW)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"objective\":\"" + "x".repeat(161) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{bad", "[]"})
    void rejectsAnUnreadableBody(String body) throws Exception {
        mvc.perform(post(PREVIEW).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_BODY"));
    }

    @Test
    void rejectsAnUnsupportedContentType() throws Exception {
        mvc.perform(post(PREVIEW).contentType(MediaType.TEXT_PLAIN).content("text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
    }

    @Test
    void namesTheAllowedMethodWhenTheMethodIsWrong() throws Exception {
        mvc.perform(post("/api/learning-objective"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"));
    }
}
