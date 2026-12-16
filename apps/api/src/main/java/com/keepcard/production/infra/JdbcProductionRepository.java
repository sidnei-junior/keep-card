package com.keepcard.production.infra;

import com.keepcard.production.application.ProductionRepository;
import com.keepcard.production.domain.ProductionEntry;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** {@link ProductionRepository} on the {@code production_entries} table, a plain table without JPA entities. */
@Repository
public class JdbcProductionRepository implements ProductionRepository {

    private final JdbcClient jdbc;

    /**
     * Creates the repository.
     *
     * @param jdbc database access
     */
    public JdbcProductionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ProductionEntry> findBetween(LocalDate from, LocalDate to) {
        return jdbc.sql("""
                        SELECT produced_on, product_id, quantity, unit_cost
                        FROM production_entries
                        WHERE produced_on BETWEEN :from AND :to
                        """)
                .param("from", from)
                .param("to", to)
                .query((row, index) -> new ProductionEntry(
                        row.getObject("produced_on", LocalDate.class),
                        row.getObject("product_id", UUID.class),
                        row.getInt("quantity"),
                        row.getInt("unit_cost")))
                .list();
    }

    @Override
    public void replaceDay(LocalDate day, List<ProductionEntry> entries, Instant recordedAt) {
        jdbc.sql("DELETE FROM production_entries WHERE produced_on = :day")
                .param("day", day)
                .update();
        for (var entry : entries) {
            jdbc.sql("""
                            INSERT INTO production_entries (produced_on, product_id, quantity, unit_cost, recorded_at)
                            VALUES (:day, :productId, :quantity, :unitCost, :recordedAt)
                            """)
                    .param("day", entry.day())
                    .param("productId", entry.productId())
                    .param("quantity", entry.quantity())
                    .param("unitCost", entry.unitCost())
                    .param("recordedAt", Timestamp.from(recordedAt))
                    .update();
        }
    }
}
