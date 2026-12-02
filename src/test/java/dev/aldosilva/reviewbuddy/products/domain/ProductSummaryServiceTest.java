package dev.aldosilva.reviewbuddy.products.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.aldosilva.reviewbuddy.TestcontainersConfiguration;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * End to end against Postgres with a stubbed AI generator. Not transactional: summaries are generated after the review
 * transaction commits. Seeded product 1 is made by user 2; users 1 and 2 exist, others are created here.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ProductSummaryServiceTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ProductSummaryService summaryService;

    @Autowired
    private ProductSummaryRepository summaryRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate tx;

    @MockitoBean
    private ReviewSummaryGenerator generator;

    private long productId;

    @BeforeEach
    void freshProduct() {
        // Auto-commit is off, so setup must run in a transaction to be visible to the services.
        tx.executeWithoutResult(status -> {
            jdbc.update("delete from product_summaries");
            jdbc.update("delete from reviews");
            for (long id = 10; id < 14; id++) {
                jdbc.update(
                        "insert into users (id, name, email, password, role) select ?, ?, ?, password, role from users where id = 1 on conflict do nothing",
                        id,
                        "Reviewer " + id,
                        "r" + id + "@example.com");
            }
        });
        productId = 1L;
    }

    /** This test commits data to the shared database, so it must leave it as it found it for other test classes. */
    @AfterEach
    void cleanUp() {
        tx.executeWithoutResult(status -> {
            jdbc.update("delete from product_summaries");
            jdbc.update("delete from reviews");
            jdbc.update("delete from users where id between 10 and 13");
        });
    }

    private void review(long reviewerId) {
        reviewService.createReview(new CreateReviewCmd(productId, reviewerId, 4, "liked " + reviewerId, "improve"));
    }

    @Test
    void noSummaryBelowThreeReviews() throws Exception {
        review(10);
        review(11);
        summaryService.regenerate(productId);

        verify(generator, never()).generate(anyList());
        assertThat(summaryRepository.findByProductId(productId)).isEmpty();
    }

    @Test
    void thirdReviewTriggersSummaryFromAllReviewsAndRecordsCount() {
        when(generator.generate(anyList())).thenReturn(new ReviewSummaryGenerator.Summary("L1", "I1"));
        review(10);
        review(11);
        review(12);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            var saved = summaryRepository.findByProductId(productId).orElseThrow();
            assertThat(saved.getReviewCount()).isEqualTo(3);
            assertThat(saved.getLikedSummary()).isEqualTo("L1");
        });
    }

    @Test
    void newReviewRegeneratesExistingSummary() {
        when(generator.generate(anyList()))
                .thenReturn(new ReviewSummaryGenerator.Summary("L1", "I1"))
                .thenReturn(new ReviewSummaryGenerator.Summary("L2", "I2"));
        review(10);
        review(11);
        review(12);
        await().atMost(Duration.ofSeconds(10))
                .until(() -> summaryRepository.findByProductId(productId).isPresent());

        review(13);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            var saved = summaryRepository.findByProductId(productId).orElseThrow();
            assertThat(saved.getReviewCount()).isEqualTo(4);
            assertThat(saved.getLikedSummary()).isEqualTo("L2");
        });
    }

    @Test
    void generationFailureKeepsReviewAndPreviousSummary() {
        when(generator.generate(anyList()))
                .thenReturn(new ReviewSummaryGenerator.Summary("L1", "I1"))
                .thenThrow(new IllegalStateException("provider down"));
        review(10);
        review(11);
        review(12);
        await().atMost(Duration.ofSeconds(10))
                .until(() -> summaryRepository.findByProductId(productId).isPresent());

        review(13); // must not throw

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(
                        () -> verify(generator, org.mockito.Mockito.times(2)).generate(anyList()));
        assertThat(reviewService.listReviews(productId)).hasSize(4);
        var saved = summaryRepository.findByProductId(productId).orElseThrow();
        assertThat(saved.getReviewCount()).isEqualTo(3);
        assertThat(saved.getLikedSummary()).isEqualTo("L1");
    }

    @Test
    void olderSnapshotNeverOverwritesOneBasedOnMoreReviews() {
        tx.executeWithoutResult(status -> summaryRepository.saveIfNotOlder(productId, "new", "new", 5));

        var updated = tx.execute(status -> summaryRepository.saveIfNotOlder(productId, "old", "old", 3));

        assertThat(updated).isZero();
        var saved = summaryRepository.findByProductId(productId).orElseThrow();
        assertThat(saved.getLikedSummary()).isEqualTo("new");
        assertThat(saved.getReviewCount()).isEqualTo(5);
        assertThat(List.of(saved)).hasSize(1);
    }
}
