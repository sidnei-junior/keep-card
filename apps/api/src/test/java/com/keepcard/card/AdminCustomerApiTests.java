package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.IssueCard;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@Tag("integration")
@SpringBootTest(properties = {"keepcard.admin.email=admin@store.test", "keepcard.admin.password=admin-secret"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AdminCustomerApiTests {

    private static final String CUSTOMERS = "/api/admin/customers";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private IssueCard issueCard;

    private String adminToken = "";

    @BeforeEach
    void logInAsAdmin() throws Exception {
        var logIn = mvc.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "admin@store.test", "password": "admin-secret"}
                        """)
                .exchange();
        adminToken = JsonPath.read(logIn.getResponse().getContentAsString(), "$.accessToken");
    }

    @Test
    void searchesByNameIgnoringCase() {
        issueCard.toNewCustomer("Zeca Busca", null);
        issueCard.toNewCustomer("Outra Pessoa", null);

        assertThat(search("zeca bus"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Zeca Busca");
    }

    @Test
    void treatsLikeWildcardsAsText() {
        issueCard.toNewCustomer("Wild 100% Real", null);
        issueCard.toNewCustomer("Wild 1000 Real", null);

        assertThat(search("100%"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Wild 100% Real");
    }

    @Test
    void searchesByAccountEmail() throws Exception {
        var tag = UUID.randomUUID().toString().substring(0, 8);
        signUp("Conta " + tag, "mail-" + tag + "@example.com");

        assertThat(search("MAIL-" + tag))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].email")
                .asArray()
                .containsExactly("mail-" + tag + "@example.com");
    }

    @Test
    void searchesByAnyPartOfThePhone() {
        var phone = "849" + String.format("%08d", Math.floorMod(System.nanoTime(), 100_000_000L));
        issueCard.toNewCustomer("Fone Teste", phone);

        assertThat(search(phone.substring(3, 9)))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].phone")
                .asArray()
                .containsExactly(phone);
    }

    @Test
    void blankQueryFindsNothing() {
        assertThat(search(" ")).hasStatusOk().bodyJson().isEqualTo("[]");
    }

    @Test
    void requiresAnAdmin() {
        assertThat(mvc.get().uri(CUSTOMERS).param("query", "a")).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.post()
                        .uri(CUSTOMERS + "/{id}/link", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\": \"" + UUID.randomUUID() + "\"}"))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void linksAnAnonymousCustomerToAnAccountOnce() throws Exception {
        var email = "isabel-" + UUID.randomUUID() + "@example.com";
        var accountId = signUp("Isabel", email);
        var anonymousId = issueCard
                .toNewCustomer("Isabel Balcão", null)
                .owner()
                .customer()
                .id();

        assertThat(link(anonymousId, accountId)).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"id": "%s", "name": "Isabel Balcão", "accountId": "%s", "email": "%s", "anonymous": false}
                        """.formatted(
                        anonymousId, accountId, email));
        assertThat(link(anonymousId, accountId))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("customer-already-linked");
    }

    @Test
    void explainsUnknownCustomersAndAccounts() {
        var anonymousId =
                issueCard.toNewCustomer("Sem Conta", null).owner().customer().id();

        assertThat(link(anonymousId, UUID.randomUUID()))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("account-not-found");
        assertThat(link(UUID.randomUUID(), UUID.randomUUID()))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("customer-not-found");
    }

    @Test
    void requiresTheAccountId() {
        var anonymousId =
                issueCard.toNewCustomer("Sem Conta", null).owner().customer().id();

        assertThat(mvc.post()
                        .uri(CUSTOMERS + "/{id}/link", anonymousId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    private UUID signUp(String name, String email) throws Exception {
        var signUp = mvc.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "email": "%s", "password": "secret123"}
                        """.formatted(name, email))
                .exchange();
        String token = JsonPath.read(signUp.getResponse().getContentAsString(), "$.accessToken");
        var me = new AtomicReference<String>();
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            var response = mvc.get()
                    .uri("/api/customers/me")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .exchange();
            assertThat(response).hasStatusOk();
            me.set(JsonPath.read(response.getResponse().getContentAsString(), "$.id"));
        });
        return UUID.fromString(me.get());
    }

    private MvcTestResult link(UUID customerId, UUID accountId) {
        return mvc.post()
                .uri(CUSTOMERS + "/{id}/link", customerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"accountId\": \"" + accountId + "\"}")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }

    private MvcTestResult search(String query) {
        return mvc.get()
                .uri(CUSTOMERS)
                .param("query", query)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }
}
