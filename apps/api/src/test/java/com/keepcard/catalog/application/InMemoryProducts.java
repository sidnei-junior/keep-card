package com.keepcard.catalog.application;

import com.keepcard.catalog.domain.Product;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class InMemoryProducts implements ProductRepository {

    private final Map<UUID, Product> byId = new LinkedHashMap<>();

    @Override
    public void save(Product product) {
        byId.put(product.id(), product);
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override
    public Optional<Product> findByName(String name) {
        var key = Product.nameKey(name);
        return byId.values().stream()
                .filter(product -> Product.nameKey(product.details().name()).equals(key))
                .findFirst();
    }

    @Override
    public List<Product> findAll() {
        return byId.values().stream()
                .sorted(Comparator.comparing(
                                (Product product) -> !product.details().active())
                        .thenComparing(
                                product -> Product.nameKey(product.details().name())))
                .toList();
    }

    int size() {
        return byId.size();
    }
}
