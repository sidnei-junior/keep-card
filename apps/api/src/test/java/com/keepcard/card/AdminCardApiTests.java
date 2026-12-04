package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.CustomerRepository;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@Tag("integration")
@SpringBootTest(properties = {"keepcard.admin.email=admin@store.test", "keepcard.admin.password=admin-secret"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminCardApiTests {

    private static final String CARDS = "/api/admin/cards";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private CustomerRepository customers;

    private String adminToken = "";

    @BeforeEach
    void logInAsAdmin() throws Exception {
        adminToken = token(postJson("/api/auth/login", """
                {"email": "admin@store.test", "password": "admin-secret"}
                """, null));
    }

    @Test
    void issuesToANewAnonymousCustomerAndListsTheCard() throws Exception {
        var issued = issue("""
                {"customerName": "Bia Anônima", "customerPhone": "(84) 99818-3984"}
                """);
        assertThat(issued).hasStatus(HttpStatus.CREATED);
        var body = issued.getResponse().getContentAsString();
        assertThat((Boolean) JsonPath.read(body, "$.customer.anonymous")).isTrue();
        assertThat(JsonPath.<String>read(body, "$.customer.email")).isNull();
        assertThat(JsonPath.<String>read(body, "$.customer.phone")).isEqualTo("84998183984");
        String id = JsonPath.read(body, "$.id");

        assertThat(mvc.get().uri(CARDS).header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[?(@.id == '" + id + "')].customer.name")
                .asArray()
                .containsExactly("Bia Anônima");
    }

    @Test
    void issuesToACustomerWithAnAccountShowingTheEmail() throws Exception {
        var signUp = postJson("/api/auth/signup", """
                {"name": "Davi", "email": "davi@example.com", "password": "secret123", "phone": "+55 84 3322-1100"}
                """, null);
        String accountId = JsonPath.read(signUp.getResponse().getContentAsString(), "$.account.id");
        await().atMost(Duration.ofSeconds(10))
                .until(() -> customers.findById(UUID.fromString(accountId)).isPresent());
        assertThat(customers.findById(UUID.fromString(accountId)).orElseThrow().phone())
                .isEqualTo("558433221100");

        var first = issue("{\"customerId\": \"" + accountId + "\"}");
        var second = issue("{\"customerId\": \"" + accountId + "\"}");

        assertThat(first)
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .extractingPath("$.customer.email")
                .isEqualTo("davi@example.com");
        long firstNumber = ((Number) JsonPath.read(first.getResponse().getContentAsString(), "$.number")).longValue();
        long secondNumber = ((Number) JsonPath.read(second.getResponse().getContentAsString(), "$.number")).longValue();
        assertThat(secondNumber).isGreaterThan(firstNumber);
    }

    @Test
    void unknownCustomerIsNotFound() {
        assertThat(issue("{\"customerId\": \"" + UUID.randomUUID() + "\"}"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("customer-not-found");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"customerName\": \"   \"}",
                "{\"customerId\": \"00000000-0000-0000-0000-000000000001\", \"customerName\": \"Bia\"}",
                "{\"customerName\": \"Bia\", \"customerPhone\": \"99818\"}",
                "{\"customerId\": \"00000000-0000-0000-0000-000000000001\", \"customerPhone\": \"84998183984\"}"
            })
    void requiresExactlyOneOwnerAndAValidPhone(String body) {
        assertThat(issue(body)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void customersCannotIssueCards() throws Exception {
        var customerToken = token(postJson("/api/auth/signup", """
                {"name": "Edu", "email": "edu@example.com", "password": "secret123"}
                """, null));

        assertThat(postJson(CARDS, "{\"customerName\": \"Edu\"}", customerToken))
                .hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.get().uri(CARDS)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private MvcTestResult issue(String body) {
        return postJson(CARDS, body, adminToken);
    }

    private MvcTestResult postJson(String uri, String body, String bearer) {
        var request =
                mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(body);
        if (bearer != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + bearer);
        }
        return request.exchange();
    }

    private static String token(MvcTestResult authResult) throws Exception {
        return JsonPath.read(authResult.getResponse().getContentAsString(), "$.accessToken");
    }
}
