package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.CustomerRepository;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.LinkCustomer;
import com.keepcard.card.application.PurchaseLines.Line;
import com.keepcard.card.application.RegisterPurchase;
import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.application.CreateProduct;
import com.keepcard.catalog.domain.Product;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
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
class RedemptionApiTests {

    private static final String REDEMPTIONS = "/api/admin/redemptions";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private LinkCustomer linkCustomer;

    @Autowired
    private RegisterPurchase registerPurchase;

    @Autowired
    private CreateProduct createProduct;

    @Autowired
    private CustomerRepository customers;

    private String adminToken = "";

    @BeforeEach
    void logInAsAdmin() throws Exception {
        adminToken = JsonPath.read(
                mvc.post()
                        .uri("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "admin@store.test", "password": "admin-secret"}
                                """)
                        .exchange()
                        .getResponse()
                        .getContentAsString(),
                "$.accessToken");
    }

    private UUID product(int stampValue, Integer rewardCost) {
        var name = "Resgate " + UUID.randomUUID().toString().substring(0, 8);
        return createProduct
                .handle(new Product.Details(name, 300, stampValue, rewardCost, true, ProductColor.PINK, 300))
                .id();
    }

    @Test
    void redeemsFromTheOldestCardsOfTheAccountAndCancels() throws Exception {
        var isabel = signUp("Isabel");
        var counter = issueCard
                .toNewCustomer("Isabel Balcão", null)
                .owner()
                .customer()
                .id();
        linkCustomer.handle(counter, isabel.accountId());
        var ninho = product(100, null);
        var reward = product(0, 1000);
        registerPurchase.handle(counter, null, List.of(new Line(ninho, 8)));
        registerPurchase.handle(isabel.accountId(), null, List.of(new Line(ninho, 3)));

        assertThat(get(REDEMPTIONS + "/rewards?customerId=" + isabel.accountId(), adminToken))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"available": 1100}
                        """);

        var redeemed = post(REDEMPTIONS, """
                {"customerId": "%s", "productId": "%s"}
                """.formatted(isabel.accountId(), reward));

        assertThat(redeemed).hasStatus(HttpStatus.CREATED).bodyJson().isLenientlyEqualTo("""
                {"redemption": {"cost": 1000, "productionCost": 300, "status": "ACTIVE", "customer": {"id": "%s"}},
                 "cards": [{"stamps": 800, "redeemed": 800}, {"stamps": 300, "redeemed": 200}]}
                """.formatted(
                        isabel.accountId()));
        assertThat(get("/api/rewards/me", isabel.token()))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.available")
                .isEqualTo(100);
        assertThat(get("/api/cards/me", isabel.token()))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].redeemed")
                .asArray()
                .containsExactlyInAnyOrder(800, 200);

        assertThat(post(REDEMPTIONS, """
                        {"customerId": "%s", "productId": "%s"}
                        """.formatted(isabel.accountId(), reward)))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"code": "insufficient-stamps", "cost": 1000, "available": 100}
                        """);

        String id = JsonPath.read(redeemed.getResponse().getContentAsString(), "$.redemption.id");
        assertThat(get(REDEMPTIONS + "?customerId=" + isabel.accountId(), adminToken))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].id")
                .asArray()
                .containsExactly(id);
        assertThat(post(REDEMPTIONS + "/" + id + "/cancel", ""))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"redemption": {"status": "CANCELLED"}, "cards": [{"redeemed": 0}, {"redeemed": 0}]}
                        """);
        assertThat(post(REDEMPTIONS + "/" + id + "/cancel", ""))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("redemption-cancelled");
    }

    @Test
    void explainsWhatCannotBeRedeemed() throws Exception {
        var anonymous =
                issueCard.toNewCustomer("Sem Conta", null).owner().customer().id();
        var isabel = signUp("Isabel");
        var notAReward = product(100, null);
        var reward = product(0, 500);

        assertThat(post(REDEMPTIONS, """
                        {"customerId": "%s", "productId": "%s"}
                        """.formatted(anonymous, reward)))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("customer-not-linked");
        assertThat(post(REDEMPTIONS, """
                        {"customerId": "%s", "productId": "%s"}
                        """.formatted(isabel.accountId(), notAReward)))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("reward-unavailable");
        assertThat(post(REDEMPTIONS, """
                        {"customerId": "%s", "productId": "%s"}
                        """.formatted(UUID.randomUUID(), reward))).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(post(REDEMPTIONS + "/" + UUID.randomUUID() + "/cancel", "")).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(get("/api/rewards/me", isabel.token()))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.rewards[?(@.productId == '%s')].missing".formatted(reward))
                .asArray()
                .containsExactly(500);
    }

    @Test
    void customersCannotRedeem() throws Exception {
        var isabel = signUp("Isabel");

        assertThat(mvc.post()
                        .uri(REDEMPTIONS)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + isabel.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.get().uri("/api/rewards/me")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private MvcTestResult get(String uri, String token) {
        return mvc.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange();
    }

    private MvcTestResult post(String uri, String body) {
        return mvc.post()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
    }

    private SignedUp signUp(String name) throws Exception {
        var email = "rewards-" + UUID.randomUUID() + "@example.com";
        var body = mvc.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "%s", "email": "%s", "password": "secret123"}
                        """.formatted(name, email))
                .exchange()
                .getResponse()
                .getContentAsString();
        var accountId = UUID.fromString(JsonPath.read(body, "$.account.id"));
        await().atMost(Duration.ofSeconds(10))
                .until(() -> customers.findById(accountId).isPresent());
        return new SignedUp(accountId, JsonPath.read(body, "$.accessToken"));
    }

    private record SignedUp(UUID accountId, String token) {}
}
