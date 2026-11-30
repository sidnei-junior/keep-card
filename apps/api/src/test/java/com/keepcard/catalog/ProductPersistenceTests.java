package com.keepcard.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.TestcontainersConfiguration;
import com.keepcard.catalog.application.CreateProduct;
import com.keepcard.catalog.application.GetProduct;
import com.keepcard.catalog.application.ListProducts;
import com.keepcard.catalog.application.ProductNameTakenException;
import com.keepcard.catalog.application.UpdateProduct;
import com.keepcard.catalog.domain.Product;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("integration")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ProductPersistenceTests {

    @Autowired
    private CreateProduct createProduct;

    @Autowired
    private UpdateProduct updateProduct;

    @Autowired
    private GetProduct getProduct;

    @Autowired
    private ListProducts listProducts;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void storesAndUpdatesAProduct() {
        var product = createProduct.handle(new Product.Details("Picolé Limão", 250, 50, null, true));

        var updated = updateProduct.handle(product.id(), new Product.Details("Picolé Limão", 275, 60, 800, false));

        var stored = getProduct.handle(product.id());
        assertThat(stored.details()).isEqualTo(updated.details());
        assertThat(stored.details().rewardCost()).isEqualTo(800);
        assertThat(stored.createdAt()).isEqualTo(product.createdAt());
        assertThat(stored.updatedAt()).isEqualTo(updated.updatedAt());
    }

    @Test
    void findsNamesIgnoringCase() {
        createProduct.handle(new Product.Details("Picolé Coco", 250, 50, null, true));

        assertThatThrownBy(() -> createProduct.handle(new Product.Details("PICOLÉ COCO", 250, 50, null, true)))
                .isInstanceOf(ProductNameTakenException.class);
    }

    @Test
    void databaseRejectsDuplicateNamesIgnoringCase() {
        createProduct.handle(new Product.Details("Picolé Manga", 250, 50, null, true));

        assertThatThrownBy(() -> jdbc.update("""
                        INSERT INTO products (id, name, price, stamp_value, active, created_at, updated_at)
                        VALUES (gen_random_uuid(), 'picolé manga', 1, 1, true, now(), now())
                        """)).hasMessageContaining("products_name_key");
    }

    @Test
    void listsActiveProductsFirst() {
        createProduct.handle(new Product.Details("Zz Inativo", 100, 10, null, false));
        createProduct.handle(new Product.Details("Zz Ativo", 100, 10, null, true));

        var names = listProducts.handle().stream()
                .map(product -> product.details().name())
                .toList();

        assertThat(names.indexOf("Zz Ativo")).isLessThan(names.indexOf("Zz Inativo"));
    }
}
