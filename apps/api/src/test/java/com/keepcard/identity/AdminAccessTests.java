package com.keepcard.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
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
@SpringBootTest(properties = {"keepcard.admin.email=admin@store.test", "keepcard.admin.password=admin-secret"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminAccessTests {

    private static final String ADMIN_ONLY = "/actuator/modulith";

    @Autowired
    private MockMvcTester mvc;

    @Test
    void bootstrappedAdminLogsInAndReachesAdminEndpoints() throws Exception {
        var logIn = postJson("/api/auth/login", """
                {"email": "admin@store.test", "password": "admin-secret"}
                """);
        assertThat(logIn)
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.account.role")
                .isEqualTo("ADMIN");

        assertThat(mvc.get()
                        .uri(ADMIN_ONLY)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(logIn.getResponse().getContentAsString())))
                .hasStatusOk();
    }

    @Test
    void customersCannotReachAdminEndpoints() throws Exception {
        var signUp = postJson("/api/auth/signup", """
                {"name": "Eva", "email": "eva@example.com", "password": "secret123"}
                """);

        assertThat(mvc.get()
                        .uri(ADMIN_ONLY)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                bearer(signUp.getResponse().getContentAsString())))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    private static String bearer(String authResponse) {
        String token = JsonPath.read(authResponse, "$.accessToken");
        return "Bearer " + token;
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult postJson(String uri, String body) {
        return mvc.post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }
}
