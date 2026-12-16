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
import java.util.List;
import java.util.UUID;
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

    @Autowired
    private ProductCatalog productCatalog;

    @Test
    void storesAndUpdatesAProduct() {
        var product =
                createProduct.handle(new Product.Details("Picolé Limão", 250, 100, null, true, ProductColor.PINK, 300));

        var updated = updateProduct.handle(
                product.id(), new Product.Details("Picolé Limão", 275, 200, 800, false, ProductColor.LILAC, 250));

        var stored = getProduct.handle(product.id());
        assertThat(stored.details()).isEqualTo(updated.details());
        assertThat(stored.details().rewardCost()).isEqualTo(800);
        assertThat(stored.details().color()).isEqualTo(ProductColor.LILAC);
        assertThat(stored.details().productionCost()).isEqualTo(250);
        assertThat(stored.createdAt()).isEqualTo(product.createdAt());
        assertThat(stored.updatedAt()).isEqualTo(updated.updatedAt());
    }

    @Test
    void otherModulesReadProductsThroughTheCatalog() {
        var active =
                createProduct.handle(new Product.Details("Picolé Uva", 250, 100, null, true, ProductColor.PINK, 300));
        var inactive = createProduct.handle(
                new Product.Details("Picolé Kiwi", 300, 100, null, false, ProductColor.GREEN, 120));
        var unknown = UUID.randomUUID();

        var found = productCatalog.findAllById(List.of(active.id(), inactive.id(), unknown));

        assertThat(found)
                .containsOnlyKeys(active.id(), inactive.id())
                .containsEntry(
                        active.id(),
                        new CatalogProduct(active.id(), "Picolé Uva", 250, 100, null, true, ProductColor.PINK, 300))
                .containsEntry(
                        inactive.id(),
                        new CatalogProduct(
                                inactive.id(), "Picolé Kiwi", 300, 100, null, false, ProductColor.GREEN, 120));
        assertThat(productCatalog.findAllById(List.of())).isEmpty();
    }

    @Test
    void listsActiveRewardsCheapestFirst() {
        var dear =
                createProduct.handle(new Product.Details("Prêmio Pote", 2000, 0, 1500, true, ProductColor.PINK, 300));
        var cheap =
                createProduct.handle(new Product.Details("Prêmio Picolé", 250, 0, 500, true, ProductColor.PINK, 300));
        var paused =
                createProduct.handle(new Product.Details("Prêmio Kiwi", 250, 0, 300, false, ProductColor.PINK, 300));

        var rewards =
                productCatalog.findRewards().stream().map(CatalogProduct::id).toList();

        assertThat(rewards).containsSubsequence(cheap.id(), dear.id()).doesNotContain(paused.id());
    }

    @Test
    void findsNamesIgnoringCase() {
        createProduct.handle(new Product.Details("Picolé Coco", 250, 100, null, true, ProductColor.PINK, 300));

        assertThatThrownBy(() -> createProduct.handle(
                        new Product.Details("PICOLÉ COCO", 250, 100, null, true, ProductColor.PINK, 300)))
                .isInstanceOf(ProductNameTakenException.class);
    }

    @Test
    void databaseRejectsDuplicateNamesIgnoringCase() {
        createProduct.handle(new Product.Details("Picolé Manga", 250, 100, null, true, ProductColor.PINK, 300));

        assertThatThrownBy(() -> jdbc.update("""
                        INSERT INTO products (id, name, price, stamp_value, active, color, production_cost, created_at, updated_at)
                        VALUES (gen_random_uuid(), 'picolé manga', 1, 100, true, 'PINK', 300, now(), now())
                        """)).hasMessageContaining("products_name_key");
    }

    @Test
    void listsActiveProductsFirst() {
        createProduct.handle(new Product.Details("Zz Inativo", 100, 100, null, false, ProductColor.PINK, 300));
        createProduct.handle(new Product.Details("Zz Ativo", 100, 100, null, true, ProductColor.PINK, 300));

        var names = listProducts.handle().stream()
                .map(product -> product.details().name())
                .toList();

        assertThat(names.indexOf("Zz Ativo")).isLessThan(names.indexOf("Zz Inativo"));
    }
}
