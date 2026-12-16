package com.keepcard.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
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
class AdminProductApiTests {

    private static final String PRODUCTS = "/api/admin/products";

    @Autowired
    private MockMvcTester mvc;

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

    @Test
    void createsReadsListsAndUpdatesAProduct() throws Exception {
        var created = send(mvc.post().uri(PRODUCTS), product("Dindin Goiaba", null, true));
        assertThat(created).hasStatus(HttpStatus.CREATED).headers().containsHeader(HttpHeaders.LOCATION);
        String id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        assertThat(asAdmin(mvc.get().uri(PRODUCTS + "/" + id)))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.stampValue")
                .isEqualTo(100);

        var updated = send(mvc.put().uri(PRODUCTS + "/" + id), product("Dindin Goiaba", 1000, false));
        assertThat(updated)
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.rewardCost")
                .isEqualTo(1000);
        assertThat(updated).bodyJson().extractingPath("$.active").isEqualTo(false);
        assertThat(updated).bodyJson().extractingPath("$.color").isEqualTo("AQUA");
        assertThat(updated).bodyJson().extractingPath("$.productionCost").isEqualTo(300);

        assertThat(asAdmin(mvc.get().uri(PRODUCTS)))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[?(@.id == '" + id + "')].name")
                .asArray()
                .containsExactly("Dindin Goiaba");
    }

    @Test
    void rejectsANameAlreadyInUse() {
        send(mvc.post().uri(PRODUCTS), product("Dindin Caju", null, true));

        assertThat(send(mvc.post().uri(PRODUCTS), product("DINDIN CAJU", null, true)))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("product-name-taken");
    }

    @Test
    void unknownProductIsNotFound() {
        assertThat(asAdmin(mvc.get().uri(PRODUCTS + "/" + UUID.randomUUID())))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code")
                .isEqualTo("product-not-found");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"name\": \"\", \"price\": 300, \"stampValue\": 100, \"active\": true, \"color\": \"PINK\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"stampValue\": 100, \"active\": true, \"color\": \"PINK\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": -1, \"stampValue\": 100, \"active\": true, \"color\": \"PINK\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 100, \"rewardCost\": 0, \"active\": true, \"color\": \"PINK\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 70, \"active\": true, \"color\": \"PINK\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 100, \"rewardCost\": 1050, \"active\": true, \"color\": \"PINK\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 100, \"color\": \"PINK\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 100, \"active\": true, \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 100, \"active\": true, \"color\": \"RED\", \"productionCost\": 300}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 100, \"active\": true, \"color\": \"PINK\"}",
                "{\"name\": \"Dindin\", \"price\": 300, \"stampValue\": 100, \"active\": true, \"color\": \"PINK\", \"productionCost\": -1}"
            })
    void rejectsInvalidBodies(String body) {
        assertThat(send(mvc.post().uri(PRODUCTS), body)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void customersCannotManageProducts() throws Exception {
        var customerToken = token(mvc.post()
                .uri("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Caio", "email": "caio@example.com", "password": "secret123"}
                        """)
                .exchange());

        assertThat(mvc.get().uri(PRODUCTS).header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken))
                .hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.get().uri(PRODUCTS)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private MvcTestResult send(MockMvcTester.MockMvcRequestBuilder request, String body) {
        return asAdmin(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private MvcTestResult asAdmin(MockMvcTester.MockMvcRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken).exchange();
    }

    private static String product(String name, Integer rewardCost, boolean active) {
        return """
                {"name": "%s", "price": 300, "stampValue": 100, "rewardCost": %s, "active": %s,
                 "color": "%s", "productionCost": 300}
                """.formatted(name, rewardCost, active, active ? "PINK" : "AQUA");
    }

    private static String token(MvcTestResult authResult) throws Exception {
        return JsonPath.read(authResult.getResponse().getContentAsString(), "$.accessToken");
    }
}
