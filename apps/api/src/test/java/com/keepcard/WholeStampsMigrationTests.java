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

/** Runs V10 over data written with half stamps, like production had. */
@Tag("integration")
class WholeStampsMigrationTests {

    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(DockerImageName.parse(TestcontainersConfiguration.POSTGRES_IMAGE));

    private static JdbcClient jdbc;

    @BeforeAll
    static void migrateHalfStamps() {
        POSTGRES.start();
        var dataSource =
                new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbc = JdbcClient.create(dataSource);
        Flyway.configure().dataSource(dataSource).target("9").load().migrate();
        jdbc.sql("""
                INSERT INTO products VALUES
                    ('00000000-0000-0000-0000-0000000000a1', 'Ninho', 600, 50, 1000, TRUE, now(), now()),
                    ('00000000-0000-0000-0000-0000000000a2', 'Maracujá', 800, 50, NULL, TRUE, now(), now()),
                    ('00000000-0000-0000-0000-0000000000a3', 'Antigo', 300, 70, NULL, FALSE, now(), now());
                INSERT INTO customers (id, name, created_at) VALUES
                    ('00000000-0000-0000-0000-0000000000c1', 'Full card', now()),
                    ('00000000-0000-0000-0000-0000000000c2', 'Cancelled', now()),
                    ('00000000-0000-0000-0000-0000000000c3', 'Redeemed', now());
                INSERT INTO cards (id, number, customer_id, issued_at)
                SELECT gen_random_uuid(), nextval('card_number_seq'), id, now() FROM customers
                UNION ALL
                SELECT gen_random_uuid(), nextval('card_number_seq'), '00000000-0000-0000-0000-0000000000c3', now();
                INSERT INTO purchases VALUES
                    ('00000000-0000-0000-0000-0000000000b1', '00000000-0000-0000-0000-0000000000c1',
                        '2026-12-09', 'ACTIVE', now(), now()),
                    ('00000000-0000-0000-0000-0000000000b2', '00000000-0000-0000-0000-0000000000c2',
                        '2026-12-09', 'CANCELLED', now(), now()),
                    ('00000000-0000-0000-0000-0000000000b3', '00000000-0000-0000-0000-0000000000c3',
                        '2026-12-09', 'ACTIVE', now(), now());
                INSERT INTO purchase_items VALUES
                    ('00000000-0000-0000-0000-0000000000b1', 0, '00000000-0000-0000-0000-0000000000a1',
                        'Ninho', 600, 50, 10);
                INSERT INTO stamp_entries VALUES
                    (gen_random_uuid(), '00000000-0000-0000-0000-0000000000c1',
                        '00000000-0000-0000-0000-0000000000b1', 'CREDIT', 500, now()),
                    (gen_random_uuid(), '00000000-0000-0000-0000-0000000000c2',
                        '00000000-0000-0000-0000-0000000000b2', 'CREDIT', 500, now()),
                    (gen_random_uuid(), '00000000-0000-0000-0000-0000000000c2',
                        '00000000-0000-0000-0000-0000000000b2', 'REVERSAL', -500, now()),
                    (gen_random_uuid(), '00000000-0000-0000-0000-0000000000c3',
                        '00000000-0000-0000-0000-0000000000b3', 'CREDIT', 1250, now());
                INSERT INTO redemptions VALUES
                    ('00000000-0000-0000-0000-0000000000d1', '00000000-0000-0000-0000-0000000000c3',
                        '00000000-0000-0000-0000-0000000000a1', 'Ninho', 1000, 'ACTIVE', now(), now());
                INSERT INTO redemption_parts VALUES
                    ('00000000-0000-0000-0000-0000000000d1', 0, '00000000-0000-0000-0000-0000000000c3', 1000);
                """).update();
        Flyway.configure().dataSource(dataSource).load().migrate();
    }

    @AfterAll
    static void stop() {
        POSTGRES.stop();
    }

    @Test
    void doublesProductsRoundingOddFractionsUp() {
        assertThat(texts("SELECT concat_ws(' ', name, stamp_value, reward_cost) FROM products ORDER BY id"))
                .containsExactly("Ninho 100 2000", "Maracujá 100", "Antigo 200");
    }

    @Test
    void doublesTheHistory() {
        assertThat(texts("SELECT stamp_value FROM purchase_items")).containsExactly("100");
        assertThat(texts("SELECT sum(amount) FROM stamp_entries GROUP BY customer_id ORDER BY customer_id"))
                .containsExactly("1000", "0", "2500");
        assertThat(
                        texts(
                                "SELECT concat_ws(' ', cost, amount) FROM redemptions JOIN redemption_parts ON id = redemption_id"))
                .containsExactly("2000 2000");
    }

    @Test
    void opensTheCardsTheDoubledStampsNeed() {
        assertThat(texts("SELECT count(*) FROM cards GROUP BY customer_id ORDER BY customer_id"))
                .containsExactly("2", "1", "3");
    }

    @Test
    void refusesFractionsFromNowOn() {
        assertThatThrownBy(
                        () -> jdbc.sql("UPDATE products SET stamp_value = 150").update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static List<String> texts(String sql) {
        return jdbc.sql(sql).query((row, index) -> row.getString(1)).list();
    }
}
