package io.github.ru5iru.kafkalab.starter.http;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.stream.Collectors;

@RestControllerAdvice
public final class GlobalHttpExceptionHandler extends ResponseEntityExceptionHandler {
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        String code;
        String detail;
        if (exception instanceof MethodArgumentNotValidException) {
            code = "INVALID_REQUEST";
            detail = "Request validation failed.";
        } else {
            code =
                    switch (status.value()) {
                        case 400 -> "INVALID_BODY";
                        case 404 -> "NOT_FOUND";
                        case 405 -> "METHOD_NOT_ALLOWED";
                        case 406 -> "NOT_ACCEPTABLE";
                        case 415 -> "UNSUPPORTED_MEDIA_TYPE";
                        default -> status.is5xxServerError() ? "INTERNAL_ERROR" : "HTTP_ERROR";
                    };
            detail =
                    switch (status.value()) {
                        case 400 -> "The request could not be read.";
                        case 404 -> "The requested resource was not found.";
                        case 405 -> "Use a supported HTTP method.";
                        case 406 -> "No supported response representation was requested.";
                        case 415 -> "Use a supported request content type.";
                        default -> "The request could not be completed.";
                    };
        }
        if (status.is4xxClientError()) {
            // Log the reason so it can be debugged, never the rejected value, path or body.
            logger.info(
                    "HTTP_CLIENT_ERROR status="
                            + status.value()
                            + " code="
                            + code
                            + rejectedFields(exception));
        }
        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("about:blank"));
        problem.setProperty("code", code);
        var responseHeaders = HttpHeaders.copyOf(headers);
        responseHeaders.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        return super.handleExceptionInternal(exception, problem, responseHeaders, status, request);
    }

    private static String rejectedFields(Exception exception) {
        if (!(exception instanceof MethodArgumentNotValidException invalid)) {
            return "";
        }
        return invalid.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ":" + error.getCode())
                .sorted()
                .collect(Collectors.joining(",", " fields=", ""));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(
            Exception exception, WebRequest request) {
        // Terminal HTTP boundary: report failure without logging input-bearing exception data.
        logger.error("HTTP_INTERNAL_ERROR");
        return handleExceptionInternal(
                exception, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }
}
