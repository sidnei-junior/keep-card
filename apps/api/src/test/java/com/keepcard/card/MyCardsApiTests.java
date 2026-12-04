package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.CustomerRepository;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.LinkCustomer;
import java.time.Duration;
import java.util.UUID;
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
class MyCardsApiTests {

    private static final String MY_CARDS = "/api/cards/me";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private LinkCustomer linkCustomer;

    @Autowired
    private CustomerRepository customers;

    @Test
    void listsOwnAndLinkedCardsButNotOthers() throws Exception {
        var isabel = signUp("Isabel");
        var other = signUp("Outra");
        var own = issueCard.toCustomer(isabel.accountId()).card().number();
        var counter = issueCard.toNewCustomer("Isabel balcão", null);
        linkCustomer.handle(counter.owner().customer().id(), isabel.accountId());
        issueCard.toCustomer(other.accountId());

        assertThat(mvc.get().uri(MY_CARDS).header(HttpHeaders.AUTHORIZATION, "Bearer " + isabel.token()))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        [{"number": %d, "stamps": 0, "stampCapacity": 10}, {"number": %d, "stamps": 0, "stampCapacity": 10}]
                        """.formatted(counter.card().number(), own));
    }

    @Test
    void newAccountsHaveNoCards() throws Exception {
        var nova = signUp("Nova");

        assertThat(mvc.get().uri(MY_CARDS).header(HttpHeaders.AUTHORIZATION, "Bearer " + nova.token()))
                .hasStatusOk()
                .bodyJson()
                .isEqualTo("[]");
    }

    @Test
    void requiresAuthentication() {
        assertThat(mvc.get().uri(MY_CARDS)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private SignedUp signUp(String name) throws Exception {
        var email = "cards-" + UUID.randomUUID() + "@example.com";
        var response = mvc.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "email": "%s", "password": "secret123"}
                        """.formatted(name, email))
                .exchange();
        var body = response.getResponse().getContentAsString();
        var accountId = UUID.fromString(JsonPath.read(body, "$.account.id"));
        await().atMost(Duration.ofSeconds(10))
                .until(() -> customers.findById(accountId).isPresent());
        return new SignedUp(accountId, JsonPath.read(body, "$.accessToken"));
    }

    private record SignedUp(UUID accountId, String token) {}
}
