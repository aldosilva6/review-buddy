package dev.aldosilva.reviewbuddy.products.domain;

import dev.aldosilva.reviewbuddy.products.domain.models.CategoryDto;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateProductCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.ProductDto;
import dev.aldosilva.reviewbuddy.shared.BadRequestException;
import dev.aldosilva.reviewbuddy.shared.PagedResult;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by aldo on Nov, 2026
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    ProductService(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public PagedResult<ProductDto> listProducts(
            int pageNo, int pageSize, String query, String categorySlug, String sort) {
        var pageable = PageRequest.of(Math.max(pageNo - 1, 0), pageSize, resolveSort(sort));
        return PagedResult.from(productRepository.search(escapeLike(query), categorySlug, pageable))
                .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public Optional<ProductDto> findById(Long id) {
        return productRepository.findById(id).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listCategories() {
        return categoryRepository.findAllOrderByName().stream().map(this::toDto).toList();
    }

    @Transactional
    public ProductDto createProduct(CreateProductCmd cmd) {
        var category = categoryRepository
                .findBySlug(cmd.categorySlug())
                .orElseThrow(() -> new BadRequestException("Unknown category: " + cmd.categorySlug()));
        var product = new ProductEntity();
        product.setMakerId(cmd.makerId());
        product.setName(cmd.name().trim());
        product.setTagline(cmd.tagline().trim());
        product.setDescription(cmd.description().trim());
        product.setCategory(category);
        product.setWebsiteUrl(cmd.websiteUrl().trim());
        product.setCoverImageUrl(
                cmd.coverImageUrl() == null || cmd.coverImageUrl().isBlank()
                        ? null
                        : cmd.coverImageUrl().trim());
        return toDto(productRepository.save(product));
    }

    /** Makes user text literal inside a LIKE pattern (escape char is backslash). */
    private static String escapeLike(String query) {
        return query == null
                ? null
                : query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private Sort resolveSort(String sort) {
        return switch (sort) {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "createdAt");
            case "name_asc" -> Sort.by(Sort.Direction.ASC, "name");
            case "name_desc" -> Sort.by(Sort.Direction.DESC, "name");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private ProductDto toDto(ProductEntity product) {
        return new ProductDto(
                product.getId(),
                product.getMakerId(),
                product.getName(),
                product.getTagline(),
                product.getDescription(),
                toDto(product.getCategory()),
                product.getWebsiteUrl(),
                product.getCoverImageUrl(),
                product.getCreatedAt(),
                // Reviews are not modeled yet (UC-007), so no product has a rating or any reviews.
                null,
                0L);
    }

    private CategoryDto toDto(CategoryEntity category) {
        return new CategoryDto(category.getId(), category.getName(), category.getSlug());
    }
}
