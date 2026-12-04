package io.github.ru5iru.kafkalab.starter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

class RequestValidationTest {
    @Test
    void acceptsBoundaryValuesWithoutChangingConfiguredObjective() throws Exception {
        try (var context =
                        new SpringApplication(LabStarterApplication.class).run("--server.port=0");
                var client =
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var address = previewAddress(context);
            for (var value : List.of("x", "x".repeat(160), "  Synthetic public objective  ")) {
                var body = "{\"objective\":\"" + value + "\"}";
                var response = post(client, address, body, "application/json");
                assertEquals(200, response.statusCode());
                assertTrue(
                        response.headers()
                                .firstValue("Content-Type")
                                .orElseThrow()
                                .startsWith("application/json"));
                assertEquals(body, response.body());
            }
            var get =
                    HttpRequest.newBuilder(address.resolve("/api/learning-objective"))
                            .timeout(Duration.ofSeconds(5))
                            .GET()
                            .build();
            assertEquals(
                    "{\"objective\":\"Learn native Kafka clients before Spring Kafka.\"}",
                    client.send(get, HttpResponse.BodyHandlers.ofString()).body());
        }
    }

    @Test
    void rejectsMissingNullBlankAndOversizedObjectives() throws Exception {
        try (var context =
                        new SpringApplication(LabStarterApplication.class).run("--server.port=0");
                var client =
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var address = previewAddress(context);
            var rejectedMarker = "RejectedSyntheticP220-";
            for (var body :
                    List.of(
                            "{}",
                            "{\"objective\":null}",
                            "{\"objective\":\"\"}",
                            "{\"objective\":\"   \"}",
                            "{\"objective\":\"" + "x".repeat(161) + "\"}",
                            "{\"objective\":\"" + rejectedMarker + "x".repeat(160) + "\"}")) {
                var response = post(client, address, body, "application/json");
                assertEquals(400, response.statusCode());
                assertFalse(response.body().contains(rejectedMarker));
                assertFalse(response.body().contains("\"trace\""));
                assertFalse(response.body().contains("\"exception\""));
            }
        }
    }

    @Test
    void rejectsUnreadableBodiesAndUnsupportedContentTypes() throws Exception {
        try (var context =
                        new SpringApplication(LabStarterApplication.class).run("--server.port=0");
                var client =
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var address = previewAddress(context);
            for (var body : List.of("", "null", "{bad", "[]", "{\"objective\":{}}")) {
                assertEquals(400, post(client, address, body, "application/json").statusCode());
            }
            assertEquals(
                    415,
                    post(client, address, "Synthetic public objective", "text/plain").statusCode());
        }
    }

    private static URI previewAddress(ConfigurableApplicationContext context) {
        var web = assertInstanceOf(WebServerApplicationContext.class, context);
        return URI.create(
                "http://127.0.0.1:"
                        + web.getWebServer().getPort()
                        + "/api/learning-objective/preview");
    }

    private static HttpResponse<String> post(
            HttpClient client, URI address, String body, String contentType)
            throws IOException, InterruptedException {
        var request =
                HttpRequest.newBuilder(address)
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", contentType)
                        .header("Accept", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
