package io.github.ru5iru.kafkalab.starter;

import io.github.ru5iru.kafkalab.starter.learning.StarterProperties;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(StarterProperties.class)
public class LabStarterApplication {
    public static void main(String[] args) {
        SpringApplication.run(LabStarterApplication.class, args);
    }
}
