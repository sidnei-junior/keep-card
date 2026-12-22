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

/** Runs V14 over purchases registered before payments were checked. */
@Tag("integration")
class PaymentMigrationTests {

    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer(DockerImageName.parse(TestcontainersConfiguration.POSTGRES_IMAGE));

    private static JdbcClient jdbc;

    @BeforeAll
    static void migrateOldPurchases() {
        POSTGRES.start();
        var dataSource =
                new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        jdbc = JdbcClient.create(dataSource);
        Flyway.configure().dataSource(dataSource).target("13").load().migrate();
        jdbc.sql("""
                INSERT INTO customers (id, name, created_at) VALUES
                    ('00000000-0000-0000-0000-0000000000c1', 'Old buyer', now());
                INSERT INTO purchases (id, customer_id, purchased_on, status, created_at, updated_at) VALUES
                    ('00000000-0000-0000-0000-0000000000b1', '00000000-0000-0000-0000-0000000000c1',
                        '2026-12-09', 'ACTIVE', '2026-12-10T12:00:00Z', now()),
                    ('00000000-0000-0000-0000-0000000000b2', '00000000-0000-0000-0000-0000000000c1',
                        '2026-12-11', 'CANCELLED', now(), now());
                """).update();
        Flyway.configure().dataSource(dataSource).load().migrate();
    }

    @AfterAll
    static void stop() {
        POSTGRES.stop();
    }

    @Test
    void treatsOldPurchasesAsPaidAtTheStartOfTheirStoreDay() {
        assertThat(texts("""
                        SELECT concat_ws(' ', payment_status, to_char(paid_at AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI'))
                        FROM purchases ORDER BY id
                        """)).containsExactly("PAID 2026-12-09T03:00", "PAID 2026-12-11T03:00");
    }

    @Test
    void refusesAPaymentTimeThatDoesNotMatchTheStatus() {
        assertThatThrownBy(() -> jdbc.sql("UPDATE purchases SET paid_at = NULL").update())
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.sql("UPDATE purchases SET payment_status = 'UNCHECKED'")
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.sql("UPDATE purchases SET payment_status = 'LATER', paid_at = NULL")
                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static List<String> texts(String sql) {
        return jdbc.sql(sql).query((row, index) -> row.getString(1)).list();
    }
}
