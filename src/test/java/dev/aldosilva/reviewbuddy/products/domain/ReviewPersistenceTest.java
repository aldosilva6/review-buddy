package dev.aldosilva.reviewbuddy.products.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.aldosilva.reviewbuddy.TestcontainersConfiguration;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.AlreadyReviewedException;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.CannotReviewOwnProductException;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.StarShareDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ProductService productService;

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
        addThirdUser();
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

    private void addThirdUser() {
        jdbcTemplate.update(
                "insert into users (id, email, password, name, role) values (3, 'third@example.com', 'x', 'Third', 'ROLE_USER')");
    }

    @Test
    void unreviewedProductHasNoRatingAndZeroReviews() {
        var product = productService.findById(1L).orElseThrow();
        var summary = reviewService.ratingSummary(1L);

        assertThat(product.averageRating()).isNull();
        assertThat(product.reviewCount()).isZero();
        assertThat(summary.averageRating()).isNull();
        assertThat(summary.distribution()).extracting("percent").containsOnly(0);
    }

    @Test
    void averageCountAndDistributionUpdateAfterEachNewReview() {
        addThirdUser();

        reviewService.createReview(new CreateReviewCmd(1L, 1L, 5, "a", "b"));
        var afterOne = reviewService.ratingSummary(1L);
        assertThat(afterOne.averageRating()).isEqualTo(5.0);
        assertThat(afterOne.reviewCount()).isEqualTo(1L);
        assertThat(afterOne.distribution().get(0)).isEqualTo(new StarShareDto(5, 100));

        reviewService.createReview(new CreateReviewCmd(1L, 3L, 4, "c", "d"));
        var afterTwo = reviewService.ratingSummary(1L);
        assertThat(afterTwo.averageRating()).isEqualTo(4.5);
        assertThat(afterTwo.reviewCount()).isEqualTo(2L);
        assertThat(afterTwo.distribution().subList(0, 2))
                .containsExactly(new StarShareDto(5, 50), new StarShareDto(4, 50));
    }

    @Test
    void productListCardAndProductPageShowTheSameAverageAndCount() {
        addThirdUser();
        reviewService.createReview(new CreateReviewCmd(1L, 1L, 5, "a", "b"));
        reviewService.createReview(new CreateReviewCmd(1L, 3L, 4, "c", "d"));

        var onPage = productService.findById(1L).orElseThrow();
        var onCard = productService.listProducts(1, 50, "TaskFlow", null, "name_asc").data().stream()
                .filter(p -> p.id().equals(1L))
                .findFirst()
                .orElseThrow();

        assertThat(onCard.averageRating()).isEqualTo(4.5).isEqualTo(onPage.averageRating());
        assertThat(onCard.reviewCount()).isEqualTo(2L).isEqualTo(onPage.reviewCount());
    }

    @Test
    void ratingsAreCountedPerProduct() {
        reviewService.createReview(new CreateReviewCmd(1L, 1L, 2, "a", "b"));
        reviewService.createReview(new CreateReviewCmd(2L, 1L, 4, "c", "d"));

        assertThat(reviewService.ratingSummary(1L).averageRating()).isEqualTo(2.0);
        assertThat(reviewService.ratingSummary(2L).averageRating()).isEqualTo(4.0);
    }
}
