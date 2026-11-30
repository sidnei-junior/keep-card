package com.keepcard.card;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.keepcard.TestcontainersConfiguration;
import com.keepcard.card.application.IssueCard;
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
        issueCard.toNewCustomer("Zeca Busca");
        issueCard.toNewCustomer("Outra Pessoa");

        assertThat(search("zeca bus"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Zeca Busca");
    }

    @Test
    void treatsLikeWildcardsAsText() {
        issueCard.toNewCustomer("Wild 100% Real");
        issueCard.toNewCustomer("Wild 1000 Real");

        assertThat(search("100%"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].name")
                .asArray()
                .containsExactly("Wild 100% Real");
    }

    @Test
    void blankQueryFindsNothing() {
        assertThat(search(" ")).hasStatusOk().bodyJson().isEqualTo("[]");
    }

    @Test
    void requiresAnAdmin() {
        assertThat(mvc.get().uri(CUSTOMERS).param("query", "a")).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private org.springframework.test.web.servlet.assertj.MvcTestResult search(String query) {
        return mvc.get()
                .uri(CUSTOMERS)
                .param("query", query)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .exchange();
    }
}
