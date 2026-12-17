package com.keepcard.production.infra;

import com.keepcard.card.SalesLedger;
import com.keepcard.catalog.ProductCatalog;
import com.keepcard.production.application.ListProduction;
import com.keepcard.production.application.ProductionRepository;
import com.keepcard.production.application.RecordProduction;
import com.keepcard.production.application.SummarizeProduction;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composition root of the production module: wires use cases to their adapters. */
@Configuration(proxyBeanMethods = false)
public class ProductionConfiguration {

    @Bean
    RecordProduction recordProduction(ProductionRepository production, ProductCatalog catalog, Clock clock) {
        return new RecordProduction(production, catalog, clock);
    }

    @Bean
    ListProduction listProduction(ProductionRepository production, ProductCatalog catalog, Clock clock) {
        return new ListProduction(production, catalog, clock);
    }

    @Bean
    SummarizeProduction summarizeProduction(
            ProductionRepository production, SalesLedger sales, ProductCatalog catalog, Clock clock) {
        return new SummarizeProduction(production, sales, catalog, clock);
    }
}
