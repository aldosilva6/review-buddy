package dev.aldosilva.reviewbuddy.products.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.aldosilva.reviewbuddy.products.domain.models.CreateProductCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.RatingStatsDto;
import dev.aldosilva.reviewbuddy.shared.BadRequestException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Created by aldo on Nov, 2026
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ReviewService reviewService;

    private static CategoryEntity category(Long id, String name, String slug) {
        var category = new CategoryEntity();
        category.setId(id);
        category.setName(name);
        category.setSlug(slug);
        return category;
    }

    @Test
    void listProductsMapsEntitiesToDtosAndPreservesPagingInfo() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);

        var product = new ProductEntity();
        product.setId(1L);
        product.setMakerId(2L);
        product.setName("TaskFlow");
        product.setTagline("Minimalist task manager for small teams");
        product.setDescription("A focused task manager.");
        product.setCategory(category(10L, "Productivity", "productivity"));
        product.setWebsiteUrl("https://taskflow.example.com");
        product.setCoverImageUrl("https://images.unsplash.com/photo-1");
        product.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));

        var expectedPageable = PageRequest.of(1, 6, Sort.by(Sort.Direction.DESC, "createdAt"));
        var page = new PageImpl<>(List.of(product), expectedPageable, 13);
        when(productRepository.search(null, null, expectedPageable)).thenReturn(page);

        var result = service.listProducts(2, 6, null, null, "newest");

        verify(productRepository).search(null, null, expectedPageable);
        assertThat(result.data()).hasSize(1);
        var dto = result.data().getFirst();
        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.makerId()).isEqualTo(2L);
        assertThat(dto.name()).isEqualTo("TaskFlow");
        assertThat(dto.tagline()).isEqualTo("Minimalist task manager for small teams");
        assertThat(dto.description()).isEqualTo("A focused task manager.");
        assertThat(dto.category().id()).isEqualTo(10L);
        assertThat(dto.category().name()).isEqualTo("Productivity");
        assertThat(dto.category().slug()).isEqualTo("productivity");
        assertThat(dto.websiteUrl()).isEqualTo("https://taskflow.example.com");
        assertThat(dto.coverImageUrl()).isEqualTo("https://images.unsplash.com/photo-1");
        assertThat(dto.createdAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(result.currentPageNo()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(13);
        assertThat(result.hasPreviousPage()).isTrue();
        assertThat(result.hasNextPage()).isTrue();
    }

    @Test
    void listProductsClampsPageNumberBelowOneToFirstPage() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        Pageable expectedPageable = PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt"));
        when(productRepository.search(null, null, expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 0));

        service.listProducts(0, 6, null, null, "newest");

        verify(productRepository).search(null, null, expectedPageable);
    }

    @Test
    void listProductsPassesSearchQueryAndCategorySlugThroughToRepository() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        var expectedPageable = PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt"));
        when(productRepository.search("flow", "productivity", expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 0));

        service.listProducts(1, 6, "flow", "productivity", "newest");

        verify(productRepository).search("flow", "productivity", expectedPageable);
    }

    @ParameterizedTest
    @CsvSource({
        "newest,createdAt,DESC",
        "oldest,createdAt,ASC",
        "name_asc,name,ASC",
        "name_desc,name,DESC",
        "unknown,createdAt,DESC"
    })
    void listProductsResolvesSortKeyToExpectedOrder(String sortKey, String property, Sort.Direction direction) {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        var expectedPageable = PageRequest.of(0, 6, Sort.by(direction, property));
        when(productRepository.search(null, null, expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 0));

        service.listProducts(1, 6, null, null, sortKey);

        verify(productRepository).search(null, null, expectedPageable);
    }

    @Test
    void findByIdMapsEntityToDto() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        var product = new ProductEntity();
        product.setId(1L);
        product.setMakerId(2L);
        product.setName("TaskFlow");
        product.setCategory(category(10L, "Productivity", "productivity"));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        var result = service.findById(1L);

        assertThat(result).hasValueSatisfying(dto -> {
            assertThat(dto.id()).isEqualTo(1L);
            assertThat(dto.makerId()).isEqualTo(2L);
            assertThat(dto.name()).isEqualTo("TaskFlow");
            assertThat(dto.category().slug()).isEqualTo("productivity");
        });
    }

    @Test
    void findByIdReturnsEmptyWhenProductDoesNotExist() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(service.findById(99L)).isEmpty();
    }

    @Test
    void listCategoriesDelegatesToRepositoryAndMapsToDto() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        when(categoryRepository.findAllOrderByName())
                .thenReturn(List.of(category(1L, "Design", "design"), category(2L, "Productivity", "productivity")));

        var categories = service.listCategories();

        assertThat(categories).hasSize(2);
        assertThat(categories.get(0).name()).isEqualTo("Design");
        assertThat(categories.get(0).slug()).isEqualTo("design");
        assertThat(categories.get(1).name()).isEqualTo("Productivity");
        assertThat(categories.get(1).slug()).isEqualTo("productivity");
    }

    @Test
    void createProductPersistsTrimmedValuesForMakerAndCategory() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        when(categoryRepository.findBySlug("design")).thenReturn(Optional.of(category(2L, "Design", "design")));
        when(productRepository.save(any(ProductEntity.class))).thenAnswer(i -> i.getArgument(0));

        var dto = service.createProduct(new CreateProductCmd(
                10L, " PixelNote ", " Visual notes ", " Desc ", "design", " https://p.example.com ", "  "));

        var saved = ArgumentCaptor.forClass(ProductEntity.class);
        verify(productRepository).save(saved.capture());
        assertThat(saved.getValue().getMakerId()).isEqualTo(10L);
        assertThat(saved.getValue().getName()).isEqualTo("PixelNote");
        assertThat(saved.getValue().getWebsiteUrl()).isEqualTo("https://p.example.com");
        assertThat(saved.getValue().getCoverImageUrl()).isNull();
        assertThat(dto.category().slug()).isEqualTo("design");
    }

    @Test
    void createProductRejectsUnknownCategory() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        when(categoryRepository.findBySlug("bogus")).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                        service.createProduct(new CreateProductCmd(10L, "N", "T", "D", "bogus", "https://x.io", null)))
                .isInstanceOf(BadRequestException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void listProductsEscapesLikeWildcardsInSearchQuery() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        var expectedPageable = PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt"));
        when(productRepository.search("100\\%\\_a\\\\b", null, expectedPageable))
                .thenReturn(new PageImpl<>(List.of(), expectedPageable, 0));

        service.listProducts(1, 6, "100%_a\\b", null, "newest");

        verify(productRepository).search("100\\%\\_a\\\\b", null, expectedPageable);
    }

    @Test
    void findByIdIncludesAverageRatingAndReviewCount() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        var product = new ProductEntity();
        product.setId(7L);
        product.setMakerId(2L);
        product.setName("TaskFlow");
        product.setTagline("t");
        product.setDescription("d");
        product.setCategory(category(1L, "Design", "design"));
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(reviewService.ratingStats(List.of(7L))).thenReturn(Map.of(7L, new RatingStatsDto(4.5, 12L)));

        var dto = service.findById(7L).orElseThrow();

        assertThat(dto.averageRating()).isEqualTo(4.5);
        assertThat(dto.reviewCount()).isEqualTo(12L);
    }

    @Test
    void findByIdOfUnreviewedProductHasNoRatingAndZeroReviews() {
        var service = new ProductService(productRepository, categoryRepository, reviewService);
        var product = new ProductEntity();
        product.setId(7L);
        product.setMakerId(2L);
        product.setName("TaskFlow");
        product.setTagline("t");
        product.setDescription("d");
        product.setCategory(category(1L, "Design", "design"));
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(reviewService.ratingStats(List.of(7L))).thenReturn(Map.of());

        var dto = service.findById(7L).orElseThrow();

        assertThat(dto.averageRating()).isNull();
        assertThat(dto.reviewCount()).isZero();
    }
}
