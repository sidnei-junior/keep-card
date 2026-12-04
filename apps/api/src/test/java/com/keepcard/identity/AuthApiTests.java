package com.keepcard.identity;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void signsUpLogsInAndReadsTheAccount() throws Exception {
        var signUp = post("/api/auth/signup", """
                {"name": "Ana", "email": "Ana.SignUp@Example.com", "password": "secret123"}
                """);
        assertThat(signUp)
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .extractingPath("$.account.email")
                .isEqualTo("ana.signup@example.com");

        var logIn = post("/api/auth/login", """
                {"email": "ana.signup@example.com", "password": "secret123"}
                """);
        assertThat(logIn).hasStatusOk();
        String token = JsonPath.read(logIn.getResponse().getContentAsString(), "$.accessToken");

        assertThat(mvc.get().uri("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .hasStatusOk()
                .bodyJson()
                .satisfies(json -> {
                    assertThat(json).extractingPath("$.name").isEqualTo("Ana");
                    assertThat(json).extractingPath("$.role").isEqualTo("CUSTOMER");
                });
    }

    @Test
    void rejectsDuplicateEmail() {
        var body = """
                {"name": "Bia", "email": "bia@example.com", "password": "secret123"}
                """;
        assertThat(post("/api/auth/signup", body)).hasStatus(HttpStatus.CREATED);

        assertThat(post("/api/auth/signup", body))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("email-already-registered");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            blank name      | {"name": " ", "email": "c@example.com", "password": "secret123"}
            invalid email   | {"name": "C", "email": "not-an-email", "password": "secret123"}
            short password  | {"name": "C", "email": "c@example.com", "password": "short"}
            short phone     | {"name": "C", "email": "c@example.com", "password": "secret123", "phone": "99818"}
            missing fields  | {}
            """)
    void rejectsInvalidSignUp(String scenario, String body) {
        assertThat(post("/api/auth/signup", body)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsWrongPassword() {
        post("/api/auth/signup", """
                {"name": "Duda", "email": "duda@example.com", "password": "secret123"}
                """);

        assertThat(post("/api/auth/login", """
                        {"email": "duda@example.com", "password": "wrong-password"}
                        """))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("invalid-credentials");
    }

    @Test
    void googleSignInAnswersUnavailableWhenNotConfigured() {
        assertThat(post("/api/auth/google", """
                        {"idToken": "any"}
                        """))
                .hasStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("google-sign-in-disabled");
    }

    @ParameterizedTest
    @CsvSource({"''", "Bearer not-a-jwt"})
    void requiresAValidToken(String authorization) {
        var request = mvc.get().uri("/api/auth/me");
        if (!authorization.isEmpty()) {
            request = request.header(HttpHeaders.AUTHORIZATION, authorization);
        }

        assertThat(request).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult post(String uri, String body) {
        return mvc.post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }
}
