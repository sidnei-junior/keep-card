package com.keepcard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class HealthEndpointTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void reportsUpWithDatabase() {
        assertThat(mvc.get().uri("/actuator/health"))
                .hasStatus(HttpStatus.OK)
                .bodyJson()
                .extractingPath("$.status")
                .isEqualTo("UP");
    }

    @ParameterizedTest
    @CsvSource({"http://localhost:3000, true", "http://localhost:5173, true", "https://evil.example, false"})
    void allowsCorsOnlyFromConfiguredOrigins(String origin, boolean allowed) {
        var result = mvc.get().uri("/actuator/health").header(HttpHeaders.ORIGIN, origin);

        if (allowed) {
            assertThat(result).hasHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin);
        } else {
            assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        }
    }
}
