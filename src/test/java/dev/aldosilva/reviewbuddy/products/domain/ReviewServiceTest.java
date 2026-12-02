package dev.aldosilva.reviewbuddy.products.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.aldosilva.reviewbuddy.products.domain.exceptions.AlreadyReviewedException;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.CannotReviewOwnProductException;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.StarShareDto;
import dev.aldosilva.reviewbuddy.shared.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private org.springframework.context.ApplicationEventPublisher events;

    private ReviewService service;

    @BeforeEach
    void setUp() {
        service = new ReviewService(reviewRepository, productRepository, events);
    }

    private static ProductEntity product(Long makerId) {
        var product = new ProductEntity();
        product.setId(7L);
        product.setMakerId(makerId);
        return product;
    }

    @Test
    void savesReviewLinkedToProductAndReviewerWithTrimmedText() {
        when(productRepository.findById(7L)).thenReturn(Optional.of(product(2L)));
        when(reviewRepository.existsByProductIdAndReviewerId(7L, 10L)).thenReturn(false);
        when(reviewRepository.save(any(ReviewEntity.class))).thenAnswer(i -> i.getArgument(0));

        var dto = service.createReview(new CreateReviewCmd(7L, 10L, 4, " Great ", " Needs dark mode "));

        var saved = ArgumentCaptor.forClass(ReviewEntity.class);
        verify(reviewRepository).save(saved.capture());
        assertThat(saved.getValue().getProductId()).isEqualTo(7L);
        assertThat(saved.getValue().getReviewerId()).isEqualTo(10L);
        assertThat(saved.getValue().getRating()).isEqualTo(4);
        assertThat(dto.liked()).isEqualTo("Great");
        assertThat(dto.improved()).isEqualTo("Needs dark mode");
    }

    @Test
    void rejectsUnknownProduct() {
        when(productRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createReview(new CreateReviewCmd(7L, 10L, 4, "a", "b")))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void rejectsMakerReviewingOwnProduct() {
        when(productRepository.findById(7L)).thenReturn(Optional.of(product(10L)));

        assertThatThrownBy(() -> service.createReview(new CreateReviewCmd(7L, 10L, 4, "a", "b")))
                .isInstanceOf(CannotReviewOwnProductException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void rejectsSecondReviewByTheSameUser() {
        when(productRepository.findById(7L)).thenReturn(Optional.of(product(2L)));
        when(reviewRepository.existsByProductIdAndReviewerId(7L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.createReview(new CreateReviewCmd(7L, 10L, 4, "a", "b")))
                .isInstanceOf(AlreadyReviewedException.class);
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void listsReviewsOfAProductAsDtosInRepositoryOrder() {
        var newer = new ReviewEntity();
        newer.setProductId(7L);
        newer.setReviewerId(11L);
        newer.setRating(5);
        newer.setLiked("new");
        newer.setImproved("n");
        var older = new ReviewEntity();
        older.setProductId(7L);
        older.setReviewerId(12L);
        older.setRating(3);
        older.setLiked("old");
        older.setImproved("o");
        when(reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(7L)).thenReturn(List.of(newer, older));

        var result = service.listReviews(7L);

        assertThat(result).extracting("liked").containsExactly("new", "old");
        assertThat(result).extracting("reviewerId").containsExactly(11L, 12L);
    }

    @Test
    void listsNothingForAProductWithoutReviews() {
        when(reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(7L)).thenReturn(List.of());

        assertThat(service.listReviews(7L)).isEmpty();
    }

    private static ReviewRepository.RatingTotals totals(long productId, long count, long total) {
        return new ReviewRepository.RatingTotals() {
            public Long getProductId() {
                return productId;
            }

            public Long getReviewCount() {
                return count;
            }

            public Long getRatingTotal() {
                return total;
            }
        };
    }

    private static ReviewRepository.StarCount starCount(int stars, long total) {
        return new ReviewRepository.StarCount() {
            public Integer getStars() {
                return stars;
            }

            public Long getTotal() {
                return total;
            }
        };
    }

    @ParameterizedTest
    @CsvSource({"2, 9, 4.5", "3, 13, 4.3", "20, 89, 4.5", "20, 88, 4.4", "1, 5, 5.0", "4, 4, 1.0", "3, 14, 4.7"})
    void averageIsRoundedHalfUpToOneDecimal(long count, long total, double expected) {
        when(reviewRepository.totalsByProductIds(List.of(7L))).thenReturn(List.of(totals(7L, count, total)));

        var stats = service.ratingStats(List.of(7L));

        assertThat(stats.get(7L).averageRating()).isEqualTo(expected);
        assertThat(stats.get(7L).reviewCount()).isEqualTo(count);
    }

    @Test
    void unreviewedProductsAreAbsentFromRatingStats() {
        when(reviewRepository.totalsByProductIds(List.of(7L, 8L))).thenReturn(List.of(totals(7L, 2, 9)));

        assertThat(service.ratingStats(List.of(7L, 8L))).containsOnlyKeys(7L);
    }

    @Test
    void ratingStatsOfNoProductsQueriesNothing() {
        assertThat(service.ratingStats(List.of())).isEmpty();
        verify(reviewRepository, never()).totalsByProductIds(any());
    }

    @Test
    void summaryListsFiveToOneStarsWithPercentagesAndZeroForMissingLevels() {
        // 12 reviews: 7x5, 3x4, 1x3, 1x2 -> total 7*5+3*4+3+2 = 52
        when(reviewRepository.totalsByProductIds(List.of(7L))).thenReturn(List.of(totals(7L, 12, 52)));
        when(reviewRepository.countByStars(7L))
                .thenReturn(List.of(starCount(5, 7), starCount(4, 3), starCount(3, 1), starCount(2, 1)));

        var summary = service.ratingSummary(7L);

        assertThat(summary.averageRating()).isEqualTo(4.3);
        assertThat(summary.reviewCount()).isEqualTo(12L);
        assertThat(summary.distribution())
                .containsExactly(
                        new StarShareDto(5, 58),
                        new StarShareDto(4, 25),
                        new StarShareDto(3, 8),
                        new StarShareDto(2, 8),
                        new StarShareDto(1, 0));
    }

    @Test
    void summaryOfUnreviewedProductHasNoAverageZeroCountAndAllZeroPercent() {
        when(reviewRepository.totalsByProductIds(List.of(7L))).thenReturn(List.of());
        when(reviewRepository.countByStars(7L)).thenReturn(List.of());

        var summary = service.ratingSummary(7L);

        assertThat(summary.averageRating()).isNull();
        assertThat(summary.reviewCount()).isZero();
        assertThat(summary.distribution()).extracting("percent").containsOnly(0);
        assertThat(summary.distribution()).extracting("stars").containsExactly(5, 4, 3, 2, 1);
    }
}
