package com.keepcard.catalog.infra;

import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.catalog.domain.Product;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** {@link ProductCatalog} reading the {@code products} table. */
@Component
public class JpaProductCatalog implements ProductCatalog {

    private final ProductJpaRepository jpa;

    /**
     * Creates the catalog view.
     *
     * @param jpa Spring Data repository
     */
    public JpaProductCatalog(ProductJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, CatalogProduct> findAllById(Collection<UUID> productIds) {
        if (productIds.isEmpty()) {
            return Map.of();
        }
        return jpa.findAllById(productIds).stream()
                .map(ProductEntity::toDomain)
                .map(JpaProductCatalog::toCatalogProduct)
                .collect(Collectors.toMap(CatalogProduct::id, Function.identity()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogProduct> findRewards() {
        return jpa.findRewards().stream()
                .map(ProductEntity::toDomain)
                .map(JpaProductCatalog::toCatalogProduct)
                .toList();
    }

    private static CatalogProduct toCatalogProduct(Product product) {
        var details = product.details();
        return new CatalogProduct(
                product.id(),
                details.name(),
                details.price(),
                details.stampValue(),
                details.rewardCost(),
                details.active(),
                details.color(),
                details.productionCost());
    }
}
