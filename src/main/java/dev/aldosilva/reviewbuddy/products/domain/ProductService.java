package dev.aldosilva.reviewbuddy.products.domain;

import dev.aldosilva.reviewbuddy.products.domain.models.CategoryDto;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateProductCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.ProductDto;
import dev.aldosilva.reviewbuddy.products.domain.models.RatingStatsDto;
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

    private static final RatingStatsDto NO_REVIEWS = new RatingStatsDto(null, 0L);

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ReviewService reviewService;

    ProductService(
            ProductRepository productRepository, CategoryRepository categoryRepository, ReviewService reviewService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.reviewService = reviewService;
    }

    @Transactional(readOnly = true)
    public PagedResult<ProductDto> listProducts(
            int pageNo, int pageSize, String query, String categorySlug, String sort) {
        var pageable = PageRequest.of(Math.max(pageNo - 1, 0), pageSize, resolveSort(sort));
        var page = productRepository.search(escapeLike(query), categorySlug, pageable);
        var stats = reviewService.ratingStats(
                page.getContent().stream().map(ProductEntity::getId).toList());
        return PagedResult.from(page).map(product -> toDto(product, stats.getOrDefault(product.getId(), NO_REVIEWS)));
    }

    @Transactional(readOnly = true)
    public Optional<ProductDto> findById(Long id) {
        return productRepository
                .findById(id)
                .map(product ->
                        toDto(product, reviewService.ratingStats(List.of(id)).getOrDefault(id, NO_REVIEWS)));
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
        return toDto(productRepository.save(product), NO_REVIEWS);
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

    private ProductDto toDto(ProductEntity product, RatingStatsDto rating) {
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
                rating.averageRating(),
                rating.reviewCount());
    }

    private CategoryDto toDto(CategoryEntity category) {
        return new CategoryDto(category.getId(), category.getName(), category.getSlug());
    }
}
