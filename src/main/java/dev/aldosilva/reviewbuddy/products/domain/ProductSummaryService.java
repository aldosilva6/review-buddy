package dev.aldosilva.reviewbuddy.products.domain;

import dev.aldosilva.reviewbuddy.products.domain.models.ProductSummaryDto;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ProductSummaryService {

    /** Reviews a product needs before a summary is generated. */
    public static final int MIN_REVIEWS = 3;

    private static final Logger LOG = LoggerFactory.getLogger(ProductSummaryService.class);

    private final ReviewRepository reviewRepository;
    private final ProductSummaryRepository summaryRepository;
    private final ReviewSummaryGenerator generator;
    private final TransactionTemplate tx;

    ProductSummaryService(
            ReviewRepository reviewRepository,
            ProductSummaryRepository summaryRepository,
            ReviewSummaryGenerator generator,
            TransactionTemplate tx) {
        this.reviewRepository = reviewRepository;
        this.summaryRepository = summaryRepository;
        this.generator = generator;
        this.tx = tx;
    }

    /** The stored summary, if one has been generated. */
    @Transactional(readOnly = true)
    public Optional<ProductSummaryDto> findSummary(Long productId) {
        return summaryRepository
                .findByProductId(productId)
                .map(s -> new ProductSummaryDto(s.getLikedSummary(), s.getImprovedSummary(), s.getReviewCount()));
    }

    @ApplicationModuleListener
    void on(ReviewCreatedEvent event) {
        try {
            regenerate(event.productId());
        } catch (RuntimeException e) {
            // The review is already committed; a failure keeps the previous summary and the next review retries.
            LOG.warn("AI summary generation failed for product {}; keeping previous summary", event.productId(), e);
        }
    }

    /** Generates and stores a summary from all current reviews once the product has at least three. */
    void regenerate(Long productId) {
        // Read first, call the provider outside any transaction/connection, then store.
        var feedback =
                tx.execute(status -> reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(productId).stream()
                        .map(r -> new ReviewSummaryGenerator.Feedback(r.getLiked(), r.getImproved()))
                        .toList());
        if (feedback == null || feedback.size() < MIN_REVIEWS) {
            return;
        }
        var summary = generator.generate(List.copyOf(feedback));
        tx.executeWithoutResult(status ->
                summaryRepository.saveIfNotOlder(productId, summary.liked(), summary.improved(), feedback.size()));
    }
}
