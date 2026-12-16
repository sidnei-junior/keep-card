package com.keepcard.production.application;

import com.keepcard.catalog.CatalogProduct;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.production.domain.ProductionEntry;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** Turns stored entries into days with the products' current names. */
final class ProductionDays {

    private ProductionDays() {}

    static List<ProductionDay> of(Collection<ProductionEntry> entries, ProductCatalog catalog) {
        var names = catalog.findAllById(
                entries.stream().map(ProductionEntry::productId).collect(Collectors.toSet()));
        return entries.stream().collect(Collectors.groupingBy(ProductionEntry::day)).entrySet().stream()
                .map(day -> new ProductionDay(day.getKey(), lines(day.getValue(), names)))
                .sorted(Comparator.comparing(ProductionDay::day).reversed())
                .toList();
    }

    private static List<ProductionDay.Line> lines(List<ProductionEntry> entries, Map<UUID, CatalogProduct> names) {
        return entries.stream()
                .map(entry -> new ProductionDay.Line(
                        entry.productId(),
                        name(names.get(entry.productId()), entry.productId()),
                        entry.quantity(),
                        entry.unitCost()))
                .sorted(Comparator.comparing(ProductionDay.Line::name))
                .toList();
    }

    private static String name(@Nullable CatalogProduct product, UUID productId) {
        return product == null ? productId.toString() : product.name();
    }
}
