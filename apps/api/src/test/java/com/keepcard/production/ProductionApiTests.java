package com.keepcard.production;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.PurchaseRepository;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.application.CreateProduct;
import com.keepcard.catalog.application.UpdateProduct;
import com.keepcard.catalog.domain.Product;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
class ProductionApiTests {

    private static final String PRODUCTION = "/api/admin/production";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private CreateProduct createProduct;

    @Autowired
    private UpdateProduct updateProduct;

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private PurchaseRepository purchases;

    private String adminToken = "";

    @BeforeEach
    void logInAsAdmin() throws Exception {
        adminToken = token(mvc.post()
                .uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "admin@store.test", "password": "admin-secret"}
                        """)
                .exchange());
    }

    private Product product(String name, int productionCost) {
        return createProduct.handle(
                new Product.Details(name, 600, 100, null, true, ProductColor.GREEN, productionCost));
    }

    private MvcTestResult record(String day, String entries) {
        return mvc.put()
                .uri(PRODUCTION + "/" + day)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\": [" + entries + "]}")
                .exchange();
    }

    private static String entry(Product product, int quantity) {
        return "{\"productId\": \"%s\", \"quantity\": %d}".formatted(product.id(), quantity);
    }

    private MvcTestResult month(String month) {
        return mvc.get()
                .uri(PRODUCTION + "?month=" + month)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }

    @Test
    void recordsDaysAndListsTheMonth() {
        var coco = product("Produção Coco", 250);
        var uva = product("Produção Uva", 300);

        assertThat(record("2025-03-10", entry(uva, 20) + "," + entry(coco, 4)))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"day": "2025-03-10", "quantity": 24, "cost": 7000, "entries": [
                          {"productId": "%s", "name": "Produção Coco", "quantity": 4, "unitCost": 250, "cost": 1000},
                          {"productId": "%s", "name": "Produção Uva", "quantity": 20, "unitCost": 300, "cost": 6000}]}
                        """.formatted(coco.id(), uva.id()));
        record("2025-03-02", entry(uva, 10));
        record("2025-04-01", entry(uva, 99));

        assertThat(month("2025-03")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"month": "2025-03", "quantity": 34, "cost": 10000,
                         "days": [{"day": "2025-03-10", "quantity": 24}, {"day": "2025-03-02", "quantity": 10}]}
                        """);
    }

    @Test
    void comparesProductionWithSalesAndCarriesTheStock() {
        var limao = product("Insights Limão", 300);
        record("2017-12-28", entry(limao, 10));
        record("2018-01-02", entry(limao, 20));
        var customerId = issueCard
                .toNewCustomer("Insights Cliente", null)
                .owner()
                .customer()
                .id();
        var item = new PurchaseItem(limao.id(), "Insights Limão", 700, 100, 4);
        purchases.save(Purchase.register(customerId, LocalDate.parse("2018-01-03"), List.of(item), Instant.now()));

        assertThat(mvc.get()
                        .uri(PRODUCTION + "/insights?month=2018-01")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"month": "2018-01", "quantity": 20, "cost": 6000, "batches": 1, "soldCost": 1200,
                         "rewards": {"quantity": 0, "cost": 0}, "stock": {"quantity": 26, "value": 7800}}
                        """)
                .extractingPath("$.days[1]")
                .isEqualTo(Map.of(
                        "day", "2018-01-02",
                        "made", List.of(Map.of("productId", limao.id().toString(), "quantity", 20, "cost", 6000)),
                        "rewards", Map.of("quantity", 0, "cost", 0),
                        "stock", Map.of("quantity", 30, "value", 9000)));
        assertThat(mvc.get().uri(PRODUCTION + "/insights")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void countsOnlyTheChosenProducts() {
        var manga = product("Filtro Manga", 200);
        var acai = product("Filtro Açaí", 400);
        record("2022-03-30", entry(manga, 10) + "," + entry(acai, 50));
        record("2022-04-02", entry(manga, 6) + "," + entry(acai, 30));
        var customerId = issueCard
                .toNewCustomer("Filtro Produção", null)
                .owner()
                .customer()
                .id();
        var items = List.of(
                new PurchaseItem(manga.id(), "Filtro Manga", 700, 100, 3),
                new PurchaseItem(acai.id(), "Filtro Açaí", 900, 100, 20));
        purchases.save(Purchase.register(customerId, LocalDate.parse("2022-04-05"), items, Instant.now()));

        assertThat(mvc.get()
                        .uri(PRODUCTION + "/insights?month=2022-04&products=" + manga.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"month": "2022-04", "quantity": 6, "cost": 1200, "batches": 1, "soldCost": 600,
                         "rewards": {"quantity": 0, "cost": 0}, "stock": {"quantity": 13, "value": 2600}}
                        """)
                .extractingPath("$.days[1]")
                .isEqualTo(Map.of(
                        "day", "2022-04-02",
                        "made", List.of(Map.of("productId", manga.id().toString(), "quantity", 6, "cost", 1200)),
                        "rewards", Map.of("quantity", 0, "cost", 0),
                        "stock", Map.of("quantity", 16, "value", 3200)));
    }

    @Test
    void rejectsAMalformedProductId() {
        assertThat(mvc.get()
                        .uri(PRODUCTION + "/insights?products=manga")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void editingADayKeepsTheCopiedCostAndRemovesZeros() {
        var abacaxi = product("Produção Abacaxi", 200);
        var manga = product("Produção Manga", 200);
        record("2025-05-20", entry(abacaxi, 10) + "," + entry(manga, 5));
        updateProduct.handle(
                abacaxi.id(), new Product.Details("Produção Abacaxi", 600, 100, null, true, ProductColor.GREEN, 900));

        assertThat(record("2025-05-20", entry(abacaxi, 12) + "," + entry(manga, 0)))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"quantity": 12, "cost": 2400, "entries": [{"name": "Produção Abacaxi", "unitCost": 200}]}
                        """);
        assertThat(record("2025-05-20", "")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"day": "2025-05-20", "quantity": 0, "cost": 0, "entries": []}
                        """);
        assertThat(month("2025-05")).bodyJson().isLenientlyEqualTo("""
                        {"quantity": 0, "days": []}
                        """);
    }

    @Test
    void explainsWhatCannotBeRecorded() {
        var unknown = UUID.randomUUID();

        assertThat(record("2025-06-01", "{\"productId\": \"%s\", \"quantity\": 1}".formatted(unknown)))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"code": "product-not-found", "productId": "%s"}
                        """.formatted(unknown));
        assertThat(record("2999-01-01", ""))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("production-date-in-future");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"entries\": [{\"quantity\": 1}]}",
                "{\"entries\": [{\"productId\": \"00000000-0000-0000-0000-000000000001\", \"quantity\": -1}]}",
                "{\"entries\": [{\"productId\": \"00000000-0000-0000-0000-000000000001\", \"quantity\": 10000}]}",
                "{\"entries\": [{\"productId\": \"00000000-0000-0000-0000-000000000001\", \"quantity\": 1},"
                        + " {\"productId\": \"00000000-0000-0000-0000-000000000001\", \"quantity\": 2}]}"
            })
    void rejectsInvalidBodies(String body) {
        assertThat(mvc.put()
                        .uri(PRODUCTION + "/2025-06-02")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void onlyAdminsSeeTheProduction() throws Exception {
        var customerToken = token(mvc.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Duda", "email": "duda@example.com", "password": "secret123"}
                        """)
                .exchange());

        assertThat(mvc.get().uri(PRODUCTION).header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.get().uri(PRODUCTION)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private static String token(MvcTestResult authResult) throws Exception {
        return JsonPath.read(authResult.getResponse().getContentAsString(), "$.accessToken");
    }
}
