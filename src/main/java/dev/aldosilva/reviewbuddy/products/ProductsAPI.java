package dev.aldosilva.reviewbuddy.products;

import dev.aldosilva.reviewbuddy.products.domain.ProductService;
import dev.aldosilva.reviewbuddy.products.domain.models.ProductDto;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Public API of the products module. Other modules must go through this facade instead of
 * {@code products.domain}.
 */
@Component
public class ProductsAPI {

    private final ProductService productService;

    ProductsAPI(ProductService productService) {
        this.productService = productService;
    }

    public Optional<ProductDto> findById(Long id) {
        return productService.findById(id);
    }
}
