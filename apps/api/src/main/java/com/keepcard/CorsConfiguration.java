package com.keepcard;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Allows the browser apps (admin and customer web) to call the API from the origins in
 * {@code keepcard.cors.allowed-origin-patterns}. Actuator endpoints use the same patterns through
 * {@code management.endpoints.web.cors}.
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfiguration implements WebMvcConfigurer {

    private final String[] allowedOriginPatterns;

    /**
     * Creates the configuration.
     *
     * @param allowedOriginPatterns comma-separated origin patterns, e.g. {@code http://localhost:[*]}
     */
    public CorsConfiguration(@Value("${keepcard.cors.allowed-origin-patterns}") String[] allowedOriginPatterns) {
        this.allowedOriginPatterns = allowedOriginPatterns.clone();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns(allowedOriginPatterns)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE");
    }
}
