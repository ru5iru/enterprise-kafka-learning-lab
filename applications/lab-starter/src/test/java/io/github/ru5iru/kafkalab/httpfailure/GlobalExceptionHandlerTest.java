package io.github.ru5iru.kafkalab.httpfailure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import io.github.ru5iru.kafkalab.starter.LabStarterApplication;
import io.github.ru5iru.kafkalab.starter.http.GlobalHttpExceptionHandler;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

class GlobalExceptionHandlerTest {
    @Test
    void sanitizesUnexpectedFailureAndRemainsAvailable() throws Exception {
        // Outside the application's scan package; supplied only to this test context.
        try (var context =
                        new SpringApplication(LabStarterApplication.class, FailureController.class)
                                .run("--server.port=0");
                var client =
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            var web = assertInstanceOf(WebServerApplicationContext.class, context);
            var base = URI.create("http://127.0.0.1:" + web.getWebServer().getPort());
            var logger =
                    assertInstanceOf(
                            Logger.class,
                            LoggerFactory.getLogger(GlobalHttpExceptionHandler.class));
            var captured = new ListAppender<ILoggingEvent>();
            captured.start();
            logger.addAppender(captured);
            try {
                var request =
                        HttpRequest.newBuilder(
                                        base.resolve("/test/failure?input=SyntheticQueryP221"))
                                .timeout(Duration.ofSeconds(5))
                                .GET()
                                .build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                assertEquals(500, response.statusCode());
                assertEquals(
                        "application/problem+json",
                        response.headers().firstValue("Content-Type").orElseThrow());
                assertTrue(response.body().contains("\"code\":\"INTERNAL_ERROR\""));
                assertTrue(response.body().contains("\"status\":500"));
                assertTrue(response.body().contains("\"type\":\"about:blank\""));
                assertTrue(
                        response.body()
                                .contains("\"detail\":\"The request could not be completed.\""));
                for (var forbidden :
                        new String[] {
                            "Synthetic",
                            "IllegalStateException",
                            "trace",
                            "instance",
                            "/test/failure"
                        }) {
                    assertFalse(response.body().contains(forbidden));
                }
                assertEquals(1, captured.list.size());
                var event = captured.list.getFirst();
                assertEquals(Level.ERROR, event.getLevel());
                assertEquals("HTTP_INTERNAL_ERROR", event.getFormattedMessage());
                assertNull(event.getThrowableProxy());
                var healthy =
                        HttpRequest.newBuilder(base.resolve("/api/learning-objective"))
                                .timeout(Duration.ofSeconds(5))
                                .GET()
                                .build();
                assertEquals(
                        200,
                        client.send(healthy, HttpResponse.BodyHandlers.ofString()).statusCode());
            } finally {
                logger.detachAppender(captured);
                captured.stop();
            }
        }
    }

    @RestController
    static final class FailureController {
        @GetMapping("/test/failure")
        String fail() {
            throw new IllegalStateException(
                    "SyntheticFailureP221", new IllegalArgumentException("SyntheticCauseP221"));
        }
    }
}
