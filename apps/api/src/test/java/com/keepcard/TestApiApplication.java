package com.keepcard;

import org.springframework.boot.SpringApplication;

/** Runs the API locally against a Testcontainers PostgreSQL, without docker compose. */
public class TestApiApplication {

    /**
     * Starts the API with {@link TestcontainersConfiguration}.
     *
     * @param args command line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.from(ApiApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
