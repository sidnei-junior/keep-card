package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CustomerApiTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void signUpCreatesTheCustomerProfile() throws Exception {
        var signUp = mvc.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Flora", "email": "flora@example.com", "password": "secret123"}
                        """)
                .exchange();
        String token = JsonPath.read(signUp.getResponse().getContentAsString(), "$.accessToken");

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(
                                mvc.get().uri("/api/customers/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                        .hasStatusOk()
                        .bodyJson()
                        .extractingPath("$.name")
                        .isEqualTo("Flora"));
    }

    @Test
    void requiresAuthentication() {
        assertThat(mvc.get().uri("/api/customers/me")).hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
