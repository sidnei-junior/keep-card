package com.keepcard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** Runs V11 over products created before colors and production costs existed. */
@Tag("integration")
class ProductColorMigrationTests {

    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(DockerImageName.parse(TestcontainersConfiguration.POSTGRES_IMAGE));

    private static JdbcClient jdbc;

    @BeforeAll
    static void migrateProductsWithoutColors() {
        POSTGRES.start();
        var dataSource =
                new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbc = JdbcClient.create(dataSource);
        Flyway.configure().dataSource(dataSource).target("10").load().migrate();
        jdbc.sql("""
                INSERT INTO products
                SELECT gen_random_uuid(), 'Sabor ' || position, 600, 100, NULL, position <> 3,
                    timestamptz '2026-12-01' + position * interval '1 hour', now()
                FROM generate_series(9, 1, -1) AS position;
                """).update();
        Flyway.configure().dataSource(dataSource).load().migrate();
    }

    @AfterAll
    static void stop() {
        POSTGRES.stop();
    }

    @Test
    void paintsProductsInCatalogOrderLikeTheSalesPanel() {
        assertThat(texts("SELECT concat_ws(' ', name, color) FROM products ORDER BY created_at"))
                .containsExactly(
                        "Sabor 1 PINK",
                        "Sabor 2 BLUE",
                        "Sabor 3 BROWN",
                        "Sabor 4 YELLOW",
                        "Sabor 5 PURPLE",
                        "Sabor 6 GREEN",
                        "Sabor 7 AQUA",
                        "Sabor 8 LILAC",
                        "Sabor 9 PINK");
    }

    @Test
    void costsThreeReaisToMakeEachProduct() {
        assertThat(texts("SELECT DISTINCT production_cost FROM products")).containsExactly("300");
    }

    @Test
    void refusesUnknownColorsAndNegativeCosts() {
        assertThatThrownBy(() -> jdbc.sql("UPDATE products SET color = 'RED'").update())
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() ->
                        jdbc.sql("UPDATE products SET production_cost = -1").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static List<String> texts(String sql) {
        return jdbc.sql(sql).query((row, index) -> row.getString(1)).list();
    }
}
