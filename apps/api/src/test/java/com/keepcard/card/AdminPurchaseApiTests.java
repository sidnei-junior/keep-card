package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.domain.Purchase;
import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.application.CreateProduct;
import com.keepcard.catalog.domain.Product;
import java.time.LocalDate;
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
class AdminPurchaseApiTests {

    private static final String PURCHASES = "/api/admin/purchases";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private CreateProduct createProduct;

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

    private UUID product(int stampValue, boolean active) {
        var name = "Compra " + UUID.randomUUID().toString().substring(0, 8);
        return createProduct
                .handle(new Product.Details(name, 300, stampValue, null, active, ProductColor.PINK, 300))
                .id();
    }

    private UUID customer() {
        return issueCard
                .toNewCustomer("Cliente Compra", null)
                .owner()
                .customer()
                .id();
    }

    @Test
    void registersAPurchaseOpensTheNextCardAndListsIt() throws Exception {
        var customerId = customer();
        var ninho = product(100, true);
        var uva = product(100, true);

        var registered = post("""
                {"customerId": "%s", "purchasedOn": "2026-11-20", "items": [
                  {"productId": "%s", "quantity": 9}, {"productId": "%s", "quantity": 3}]}
                """.formatted(customerId, ninho, uva));

        assertThat(registered).hasStatus(HttpStatus.CREATED).bodyJson().isLenientlyEqualTo("""
                        {"purchase": {"purchasedOn": "2026-11-20", "status": "ACTIVE", "total": 3600, "stamps": 1200,
                          "customer": {"id": "%s", "name": "Cliente Compra"},
                          "items": [{"productId": "%s", "unitPrice": 300, "stampValue": 100, "quantity": 9},
                                    {"productId": "%s", "quantity": 3}]},
                         "cards": [{"stamps": 1000, "stampCapacity": 10}, {"stamps": 200, "stampCapacity": 10}]}
                        """.formatted(
                        customerId, ninho, uva));
        String id = JsonPath.read(registered.getResponse().getContentAsString(), "$.purchase.id");

        assertThat(get(PURCHASES + "?customerId=" + customerId))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].id")
                .asArray()
                .containsExactly(id);
        assertThat(get(PURCHASES))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].id")
                .asArray()
                .contains(id);
        assertThat(get(PURCHASES + "/" + id))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.stamps")
                .isEqualTo(1200);
    }

    @Test
    void explainsWhatCannotBeRegistered() {
        var customerId = customer();
        var retired = product(100, false);
        var uva = product(100, true);
        var tomorrow = LocalDate.now(Purchase.STORE_ZONE).plusDays(1);

        assertThat(post(body(customerId, retired, 1)))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .isLenientlyEqualTo("{\"code\": \"product-unavailable\", \"productId\": \"%s\"}".formatted(retired));
        assertThat(post("""
                        {"customerId": "%s", "purchasedOn": "%s", "items": [{"productId": "%s", "quantity": 1}]}
                        """.formatted(customerId, tomorrow, uva)))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("purchase-date-in-future");
        assertThat(post(body(UUID.randomUUID(), uva, 1)))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("customer-not-found");
        assertThat(post("""
                        {"customerId": "%s", "items": [{"productId": "%s", "quantity": 1}, {"productId": "%s", "quantity": 2}]}
                        """.formatted(customerId, uva, uva)))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("invalid-purchase");
        assertThat(get(PURCHASES + "/" + UUID.randomUUID()))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("purchase-not-found");
    }

    @Test
    void editsAndCancelsAPurchase() throws Exception {
        var customerId = customer();
        var uva = product(100, true);
        var ninho = product(100, true);
        var created = post(body(customerId, uva, 3));
        String id = JsonPath.read(created.getResponse().getContentAsString(), "$.purchase.id");

        assertThat(put(id, """
                        {"purchasedOn": "2026-11-21", "items": [{"productId": "%s", "quantity": 2}]}
                        """.formatted(ninho))).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"purchase": {"id": "%s", "purchasedOn": "2026-11-21", "stamps": 200, "status": "ACTIVE"},
                         "cards": [{"stamps": 200}]}
                        """.formatted(id));

        assertThat(cancel(id)).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"purchase": {"id": "%s", "status": "CANCELLED"}, "cards": [{"stamps": 0}]}
                        """.formatted(id));
        assertThat(cancel(id))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("purchase-cancelled");
        assertThat(put(id, "{\"items\": [{\"productId\": \"%s\", \"quantity\": 1}]}".formatted(uva)))
                .hasStatus(HttpStatus.CONFLICT);
        assertThat(cancel(UUID.randomUUID().toString()))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("purchase-not-found");
    }

    @Test
    void checksThePaymentOfAPurchase() throws Exception {
        var created = post(body(customer(), product(100, true), 2));
        String id = JsonPath.read(created.getResponse().getContentAsString(), "$.purchase.id");
        assertThat(created).bodyJson().isLenientlyEqualTo("""
                        {"purchase": {"paymentStatus": "UNCHECKED", "paidAt": null}}
                        """);

        var paid = action(id, "pay");
        assertThat(paid).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"id": "%s", "paymentStatus": "PAID", "status": "ACTIVE", "stamps": 200}
                        """.formatted(id));
        String paidAt = JsonPath.read(paid.getResponse().getContentAsString(), "$.paidAt");
        assertThat(paidAt).isNotBlank();
        assertThat(action(id, "pay"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.paidAt")
                .isEqualTo(paidAt);
        assertThat(get(PURCHASES + "/" + id))
                .bodyJson()
                .extractingPath("$.paymentStatus")
                .isEqualTo("PAID");

        assertThat(action(id, "unpay")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"paymentStatus": "UNCHECKED", "paidAt": null}
                        """);

        cancel(id);
        assertThat(action(id, "pay"))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("purchase-cancelled");
        assertThat(action(UUID.randomUUID().toString(), "unpay")).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void filtersPurchasesByPayment() throws Exception {
        var customerId = customer();
        var uva = product(100, true);
        String unchecked =
                JsonPath.read(post(body(customerId, uva, 1)).getResponse().getContentAsString(), "$.purchase.id");
        String paid = JsonPath.read(post(body(customerId, uva, 2)).getResponse().getContentAsString(), "$.purchase.id");
        String cancelled =
                JsonPath.read(post(body(customerId, uva, 3)).getResponse().getContentAsString(), "$.purchase.id");
        action(paid, "pay");
        cancel(cancelled);
        var mine = PURCHASES + "?customerId=" + customerId;

        assertThat(get(mine + "&payment=UNCHECKED"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].id")
                .asArray()
                .containsExactly(unchecked);
        assertThat(get(mine + "&payment=PAID"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].id")
                .asArray()
                .containsExactly(paid);
        assertThat(get(mine))
                .bodyJson()
                .extractingPath("$[*].id")
                .asArray()
                .containsExactlyInAnyOrder(unchecked, paid, cancelled);
        assertThat(get(PURCHASES + "?payment=UNCHECKED"))
                .bodyJson()
                .extractingPath("$[*].id")
                .asArray()
                .contains(unchecked)
                .doesNotContain(paid, cancelled);
        assertThat(get(PURCHASES + "?payment=LATER")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void pagesThroughPurchasesAndFiltersThemByDay() {
        var customerId = customer();
        var uva = product(100, true);
        for (var day : new String[] {"2026-11-10", "2026-11-11", "2026-11-12"}) {
            assertThat(post("""
                            {"customerId": "%s", "purchasedOn": "%s", "items": [{"productId": "%s", "quantity": 1}]}
                            """.formatted(customerId, day, uva))).hasStatus(HttpStatus.CREATED);
        }
        var mine = PURCHASES + "?customerId=" + customerId;

        assertThat(get(mine + "&page=1&size=2")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"page": 1, "size": 2, "total": 3,
                         "purchases": [{"purchasedOn": "2026-11-12"}, {"purchasedOn": "2026-11-11"}]}
                        """);
        assertThat(get(mine + "&page=2&size=2")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"page": 2, "size": 2, "total": 3, "purchases": [{"purchasedOn": "2026-11-10"}]}
                        """);
        assertThat(get(mine + "&page=1&day=2026-11-11&payment=UNCHECKED"))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"page": 1, "size": 50, "total": 1, "purchases": [{"purchasedOn": "2026-11-11"}]}
                        """);
        assertThat(get(mine + "&page=1&payment=PAID"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.total")
                .isEqualTo(0);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"page=0", "page=1000001", "page=one", "page=1&size=0", "page=1&size=101", "page=1&day=11/11/2026"
            })
    void rejectsInvalidPagesAndDays(String query) {
        assertThat(get(PURCHASES + "?" + query)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void registersAPurchaseForANewCustomer() {
        var uva = product(100, true);

        assertThat(post("""
                        {"newCustomerName": "Zeca Novo", "newCustomerPhone": "(84) 3322-1100",
                         "items": [{"productId": "%s", "quantity": 1}]}
                        """.formatted(uva)))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"purchase": {"customer": {"name": "Zeca Novo", "phone": "8433221100", "anonymous": true}},
                         "cards": [{"stamps": 100}]}
                        """);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"items\": [{\"productId\": \"%s\", \"quantity\": 1}]}",
                "{\"customerId\": \"00000000-0000-0000-0000-000000000001\", \"newCustomerName\": \"Zeca\","
                        + " \"items\": [{\"productId\": \"%s\", \"quantity\": 1}]}",
                "{\"newCustomerName\": \"Zeca\", \"newCustomerPhone\": \"99818\","
                        + " \"items\": [{\"productId\": \"%s\", \"quantity\": 1}]}"
            })
    void requiresExactlyOneBuyerAndAValidPhone(String body) {
        assertThat(post(body.formatted(product(100, true)))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1000})
    void rejectsQuantitiesOutOfRange(int quantity) {
        assertThat(post(body(customer(), product(100, true), quantity))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void requiresItemsAndAnAdmin() {
        assertThat(post("{\"customerId\": \"%s\", \"items\": []}".formatted(customer())))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.get().uri(PURCHASES)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private static String body(UUID customerId, UUID productId, int quantity) {
        return """
                {"customerId": "%s", "items": [{"productId": "%s", "quantity": %d}]}
                """.formatted(customerId, productId, quantity);
    }

    private MvcTestResult post(String body) {
        return mvc.post()
                .uri(PURCHASES)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }

    private MvcTestResult put(String id, String body) {
        return mvc.put()
                .uri(PURCHASES + "/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }

    private MvcTestResult cancel(String id) {
        return action(id, "cancel");
    }

    private MvcTestResult action(String id, String action) {
        return mvc.post()
                .uri(PURCHASES + "/" + id + "/" + action)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }

    private MvcTestResult get(String uri) {
        return mvc.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }
}
