package com.keepcard.catalog.presentation;

import com.keepcard.catalog.application.CreateProduct;
import com.keepcard.catalog.application.GetProduct;
import com.keepcard.catalog.application.ListProducts;
import com.keepcard.catalog.application.UpdateProduct;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Product management for admins; {@code /api/admin/**} is restricted to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    private final CreateProduct createProduct;
    private final UpdateProduct updateProduct;
    private final ListProducts listProducts;
    private final GetProduct getProduct;

    /**
     * Creates the controller.
     *
     * @param createProduct create use case
     * @param updateProduct update use case
     * @param listProducts list use case
     * @param getProduct read use case
     */
    public AdminProductController(
            CreateProduct createProduct,
            UpdateProduct updateProduct,
            ListProducts listProducts,
            GetProduct getProduct) {
        this.createProduct = createProduct;
        this.updateProduct = updateProduct;
        this.listProducts = listProducts;
        this.getProduct = getProduct;
    }

    /**
     * Lists every product, active ones first.
     *
     * @return the products
     */
    @GetMapping
    public List<ProductResponse> list() {
        return listProducts.handle().stream().map(ProductResponse::from).toList();
    }

    /**
     * Reads one product.
     *
     * @param id product id
     * @return the product
     */
    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable UUID id) {
        return ProductResponse.from(getProduct.handle(id));
    }

    /**
     * Creates a product.
     *
     * @param request the product fields
     * @return 201 with the product and its location
     */
    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        var product = createProduct.handle(request.toDetails());
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(product.id())
                .toUri();
        return ResponseEntity.created(location).body(ProductResponse.from(product));
    }

    /**
     * Replaces a product's fields, including {@code active} and {@code rewardCost}.
     *
     * @param id product id
     * @param request the new fields
     * @return the changed product
     */
    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(updateProduct.handle(id, request.toDetails()));
    }
}
