package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.IssueCard;
import com.keepcard.card.application.PurchaseRepository;
import com.keepcard.card.domain.Purchase;
import com.keepcard.card.domain.PurchaseItem;
import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.application.CreateProduct;
import com.keepcard.catalog.domain.Product;
import java.time.Instant;
import java.time.LocalDate;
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
class SalesSummaryApiTests {

    private static final String SALES = "/api/admin/insights/sales";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private IssueCard issueCard;

    @Autowired
    private CreateProduct createProduct;

    @Autowired
    private PurchaseRepository purchases;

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

    private Product product(String name) {
        return createProduct.handle(new Product.Details(name, 600, 100, null, true, ProductColor.PINK, 300));
    }

    private Purchase buy(UUID customerId, String day, PurchaseItem... items) {
        var purchase = Purchase.register(customerId, LocalDate.parse(day), List.of(items), Instant.now());
        purchases.save(purchase);
        return purchase;
    }

    private static PurchaseItem item(Product product, int unitPrice, int quantity) {
        return new PurchaseItem(product.id(), "Nome antigo", unitPrice, 100, quantity);
    }

    private MvcTestResult get(String uri) {
        return mvc.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }

    @Test
    void summarizesAMonthWithoutCancelledPurchases() {
        var customerId = issueCard
                .toNewCustomer("Cliente Vendas", null)
                .owner()
                .customer()
                .id();
        var nutella = product("Vendas Nutella");
        var maracuja = product("Vendas Maracujá");
        buy(customerId, "2020-02-29", item(nutella, 500, 2));
        buy(customerId, "2020-03-01", item(nutella, 500, 1), item(maracuja, 800, 4));
        buy(customerId, "2020-03-01", item(nutella, 600, 1));
        buy(customerId, "2020-03-31", item(nutella, 600, 1));
        purchases.save(buy(customerId, "2020-03-15", item(nutella, 600, 90)).cancel(Instant.now()));

        assertThat(get(SALES + "?month=2020-03")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"month": "2020-03", "quantity": 7, "revenue": 4900,
                         "products": [
                           {"productId": "%2$s", "name": "Vendas Maracujá", "quantity": 4, "revenue": 3200},
                           {"productId": "%1$s", "name": "Vendas Nutella", "quantity": 3, "revenue": 1700}],
                         "days": [
                           {"day": "2020-03-01", "sales": [
                             {"productId": "%1$s", "quantity": 2, "revenue": 1100},
                             {"productId": "%2$s", "quantity": 4, "revenue": 3200}]},
                           {"day": "2020-03-31", "sales": [{"productId": "%1$s", "quantity": 1, "revenue": 600}]}],
                         "previous": {"from": "2020-02-01", "to": "2020-02-29", "quantity": 2, "revenue": 1000}}
                        """.formatted(
                        nutella.id(), maracuja.id()));
    }

    @Test
    void countsOnlyTheChosenProductsButRanksThemAll() {
        var customerId = issueCard
                .toNewCustomer("Cliente Filtro", null)
                .owner()
                .customer()
                .id();
        var morango = product("Filtro Morango");
        var coco = product("Filtro Coco");
        var limao = product("Filtro Limão");
        buy(customerId, "2021-07-20", item(morango, 500, 1), item(limao, 500, 9));
        buy(customerId, "2021-08-03", item(morango, 600, 2), item(coco, 700, 1), item(limao, 500, 8));

        assertThat(get(SALES + "?month=2021-08&products=%s,%s".formatted(morango.id(), coco.id())))
                .hasStatusOk()
                .bodyJson()
                .isLenientlyEqualTo("""
                        {"month": "2021-08", "quantity": 3, "revenue": 1900,
                         "products": [
                           {"productId": "%3$s", "quantity": 8},
                           {"productId": "%1$s", "quantity": 2},
                           {"productId": "%2$s", "quantity": 1}],
                         "days": [
                           {"day": "2021-08-03", "sales": [
                             {"productId": "%1$s", "quantity": 2, "revenue": 1200},
                             {"productId": "%2$s", "quantity": 1, "revenue": 700}]}],
                         "previous": {"quantity": 1, "revenue": 500}}
                        """.formatted(morango.id(), coco.id(), limao.id()));
    }

    @Test
    void rejectsAMalformedProductId() {
        assertThat(get(SALES + "?products=morango")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void anEmptyMonthHasNoDays() {
        assertThat(get(SALES + "?month=2019-01")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                        {"month": "2019-01", "quantity": 0, "revenue": 0, "products": [], "days": []}
                        """);
    }

    @Test
    void requiresAValidMonthAndAnAdmin() {
        assertThat(get(SALES + "?month=2026-13")).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(get(SALES)).hasStatusOk();
        assertThat(mvc.get().uri(SALES)).hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
