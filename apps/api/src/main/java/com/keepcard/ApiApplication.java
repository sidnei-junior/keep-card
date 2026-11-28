package com.keepcard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

/**
 * Entry point of the keep-card API, a modular monolith whose business modules are the direct subpackages of
 * {@code com.keepcard}.
 */
@SpringBootApplication
@Modulithic(systemName = "keep-card")
public class ApiApplication {

    /**
     * Starts the API.
     *
     * @param args command line arguments passed to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(ApiApplication.class, args);
    }
}
