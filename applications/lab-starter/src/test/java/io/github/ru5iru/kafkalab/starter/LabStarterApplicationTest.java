package io.github.ru5iru.kafkalab.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.ru5iru.kafkalab.starter.learning.LearningGuide;
import io.github.ru5iru.kafkalab.starter.learning.LearningObjectiveSource;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.web.server.context.WebServerApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

class LabStarterApplicationTest {
    @Test
    void servesTheObjectiveFromAnActiveServletApplication() throws Exception {
        var application = new SpringApplication(LabStarterApplication.class);
        assertEquals(WebApplicationType.SERVLET, application.getWebApplicationType());
        try (var context = application.run("--server.port=0");
                var client =
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            assertTrue(context.isActive());
            assertNotNull(context.getBean(LabStarterApplication.class));
            assertEquals(
                    "kafka-lab-starter",
                    context.getEnvironment().getProperty("spring.application.name"));
            assertEquals(1, context.getBeansOfType(LearningObjectiveSource.class).size());
            assertEquals(
                    "Learn native Kafka clients before Spring Kafka.",
                    context.getBean(LearningGuide.class).objective());
            assertEquals("127.0.0.1", context.getEnvironment().getProperty("server.address"));
            var web = assertInstanceOf(WebServerApplicationContext.class, context);
            assertNotNull(web.getWebServer());
            var address =
                    URI.create(
                            "http://127.0.0.1:"
                                    + web.getWebServer().getPort()
                                    + "/api/learning-objective");
            var response = request(client, address, "GET", "application/json");
            assertEquals(200, response.statusCode());
            assertTrue(
                    response.headers()
                            .firstValue("Content-Type")
                            .orElseThrow()
                            .startsWith("application/json"));
            assertEquals(
                    "{\"objective\":\"Learn native Kafka clients before Spring Kafka.\"}",
                    response.body());
        }
    }

    @Test
    void rejectsUnsupportedMethodsPathsAndRepresentations() throws Exception {
        try (var context =
                        new SpringApplication(LabStarterApplication.class).run("--server.port=0");
                var client =
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var web = assertInstanceOf(WebServerApplicationContext.class, context);
            assertNotNull(web.getWebServer());
            var address =
                    URI.create(
                            "http://127.0.0.1:"
                                    + web.getWebServer().getPort()
                                    + "/api/learning-objective");
            var method = request(client, address, "POST", "application/json");
            assertEquals(405, method.statusCode());
            assertTrue(method.headers().firstValue("Allow").orElseThrow().contains("GET"));
            assertEquals(
                    404,
                    request(client, address.resolve("/api/absent"), "GET", "application/json")
                            .statusCode());
            assertEquals(406, request(client, address, "GET", "application/xml").statusCode());
            assertEquals(200, request(client, address, "GET", "application/json").statusCode());
        }
    }

    private static HttpResponse<String> request(
            HttpClient client, URI address, String method, String accept)
            throws java.io.IOException, InterruptedException {
        var request =
                HttpRequest.newBuilder(address)
                        .timeout(Duration.ofSeconds(5))
                        .header("Accept", accept)
                        .method(method, HttpRequest.BodyPublishers.noBody())
                        .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
