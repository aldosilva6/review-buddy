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
import dev.aldosilva.reviewbuddy.shared.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProductRepository productRepository;

    private ReviewService service;

    @BeforeEach
    void setUp() {
        service = new ReviewService(reviewRepository, productRepository);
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
}
