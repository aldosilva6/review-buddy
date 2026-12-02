package dev.aldosilva.reviewbuddy.products.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.aldosilva.reviewbuddy.TestcontainersConfiguration;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.AlreadyReviewedException;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.CannotReviewOwnProductException;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/** Runs against the migrated Postgres schema; seeded product 1 is made by user 2, user 1 is the admin. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class ReviewPersistenceTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ReviewRepository reviewRepository;

    @Test
    void persistsReviewWithProductReviewerAndSubmissionTime() {
        var dto = reviewService.createReview(new CreateReviewCmd(1L, 1L, 5, "Loved it", "More integrations"));

        var saved = reviewRepository.findById(dto.id()).orElseThrow();
        assertThat(saved.getProductId()).isEqualTo(1L);
        assertThat(saved.getReviewerId()).isEqualTo(1L);
        assertThat(saved.getRating()).isEqualTo(5);
        assertThat(saved.getLiked()).isEqualTo("Loved it");
        assertThat(saved.getImproved()).isEqualTo("More integrations");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void secondReviewByTheSameUserIsRejected() {
        reviewService.createReview(new CreateReviewCmd(1L, 1L, 5, "a", "b"));

        assertThatThrownBy(() -> reviewService.createReview(new CreateReviewCmd(1L, 1L, 3, "c", "d")))
                .isInstanceOf(AlreadyReviewedException.class);
    }

    @Test
    void differentUsersCanReviewTheSameProduct() {
        reviewService.createReview(new CreateReviewCmd(1L, 1L, 5, "a", "b"));

        assertThat(reviewService.createReview(new CreateReviewCmd(2L, 1L, 4, "c", "d")))
                .isNotNull();
    }

    @Test
    void makerCannotReviewOwnProduct() {
        assertThatThrownBy(() -> reviewService.createReview(new CreateReviewCmd(1L, 2L, 5, "a", "b")))
                .isInstanceOf(CannotReviewOwnProductException.class);
    }

    @Test
    void listsReviewsMostRecentFirstAndOnlyForTheRequestedProduct() {
        reviewService.createReview(new CreateReviewCmd(1L, 1L, 5, "first", "a"));
        reviewService.createReview(new CreateReviewCmd(1L, 3L, 4, "second", "b"));
        reviewService.createReview(new CreateReviewCmd(2L, 1L, 2, "other product", "c"));

        var reviews = reviewService.listReviews(1L);

        assertThat(reviews).extracting("liked").containsExactly("second", "first");
    }

    @Test
    void listsNothingForProductWithoutReviews() {
        assertThat(reviewService.listReviews(1L)).isEmpty();
    }
}
