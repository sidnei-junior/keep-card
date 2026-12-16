package com.keepcard.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.keepcard.catalog.ProductColor;
import com.keepcard.catalog.domain.Product;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductUseCasesTest {

    private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");
    private static final Product.Details UVA =
            new Product.Details("Dindin Uva", 300, 100, null, true, ProductColor.PINK, 300);

    private final InMemoryProducts products = new InMemoryProducts();
    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
    private final CreateProduct createProduct = new CreateProduct(products, clock);
    private final UpdateProduct updateProduct = new UpdateProduct(products, clock);
    private final ListProducts listProducts = new ListProducts(products);
    private final GetProduct getProduct = new GetProduct(products);

    @Test
    void createsAndReadsAProduct() {
        var product = createProduct.handle(UVA);

        assertThat(getProduct.handle(product.id())).isEqualTo(product);
        assertThat(product.createdAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Dindin Uva", "DINDIN UVA", " dindin uva "})
    void rejectsANameAlreadyInUse(String name) {
        createProduct.handle(UVA);

        assertThatThrownBy(() ->
                        createProduct.handle(new Product.Details(name, 100, 100, null, true, ProductColor.PINK, 300)))
                .isInstanceOf(ProductNameTakenException.class);
        assertThat(products.size()).isEqualTo(1);
    }

    @Test
    void updatesDetailsKeepingTheName() {
        var product = createProduct.handle(UVA);

        var updated = updateProduct.handle(
                product.id(), new Product.Details("dindin uva", 350, 100, 1000, false, ProductColor.PINK, 300));

        assertThat(updated.details().price()).isEqualTo(350);
        assertThat(updated.details().rewardCost()).isEqualTo(1000);
        assertThat(updated.details().active()).isFalse();
        assertThat(getProduct.handle(product.id())).isEqualTo(updated);
    }

    @Test
    void updateRejectsTheNameOfAnotherProduct() {
        createProduct.handle(UVA);
        var morango = createProduct.handle(
                new Product.Details("Dindin Morango", 300, 100, null, true, ProductColor.PINK, 300));

        assertThatThrownBy(() -> updateProduct.handle(morango.id(), UVA)).isInstanceOf(ProductNameTakenException.class);
    }

    @Test
    void unknownIdsAreNotFound() {
        var id = UUID.randomUUID();

        assertThatThrownBy(() -> getProduct.handle(id)).isInstanceOf(ProductNotFoundException.class);
        assertThatThrownBy(() -> updateProduct.handle(id, UVA)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void listsActiveProductsFirstThenByName() {
        createProduct.handle(new Product.Details("Dindin Morango", 300, 100, null, false, ProductColor.PINK, 300));
        createProduct.handle(UVA);
        createProduct.handle(new Product.Details("Açaí", 1200, 300, null, true, ProductColor.PINK, 300));

        assertThat(listProducts.handle())
                .extracting(product -> product.details().name())
                .containsExactly("Açaí", "Dindin Uva", "Dindin Morango");
    }
}
