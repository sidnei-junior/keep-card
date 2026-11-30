package com.keepcard.catalog.infra;

import com.keepcard.catalog.application.ProductRepository;
import com.keepcard.catalog.domain.Product;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** {@link ProductRepository} backed by PostgreSQL through JPA. */
@Repository
public class JpaProductRepository implements ProductRepository {

    private final ProductJpaRepository jpa;

    /**
     * Creates the repository.
     *
     * @param jpa Spring Data repository
     */
    public JpaProductRepository(ProductJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(Product product) {
        jpa.save(ProductEntity.from(product));
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return jpa.findById(id).map(ProductEntity::toDomain);
    }

    @Override
    public Optional<Product> findByName(String name) {
        return jpa.findByNameKey(Product.nameKey(name)).map(ProductEntity::toDomain);
    }

    @Override
    public List<Product> findAll() {
        return jpa.findAllForCatalog().stream().map(ProductEntity::toDomain).toList();
    }
}
