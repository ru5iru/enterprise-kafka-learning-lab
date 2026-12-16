package io.github.ru5iru.kafkalab.springkafka;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** What a client sends to {@code POST /orders}. */
public record OrderRequest(
        @NotBlank @Size(max = 40) String customer, @NotBlank @Size(max = 80) String item) {}
