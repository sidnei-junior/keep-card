package com.keepcard.catalog.infra;

import com.keepcard.catalog.application.CreateProduct;
import com.keepcard.catalog.application.GetProduct;
import com.keepcard.catalog.application.ListProducts;
import com.keepcard.catalog.application.ProductRepository;
import com.keepcard.catalog.application.UpdateProduct;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composition root of the catalog module: wires use cases to their adapters. */
@Configuration(proxyBeanMethods = false)
public class CatalogConfiguration {

    @Bean
    CreateProduct createProduct(ProductRepository products, Clock clock) {
        return new CreateProduct(products, clock);
    }

    @Bean
    UpdateProduct updateProduct(ProductRepository products, Clock clock) {
        return new UpdateProduct(products, clock);
    }

    @Bean
    ListProducts listProducts(ProductRepository products) {
        return new ListProducts(products);
    }

    @Bean
    GetProduct getProduct(ProductRepository products) {
        return new GetProduct(products);
    }
}
