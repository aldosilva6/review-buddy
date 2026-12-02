package dev.aldosilva.reviewbuddy.products.domain;

import dev.aldosilva.reviewbuddy.products.domain.exceptions.AlreadyReviewedException;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.CannotReviewOwnProductException;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.RatingStatsDto;
import dev.aldosilva.reviewbuddy.products.domain.models.RatingSummaryDto;
import dev.aldosilva.reviewbuddy.products.domain.models.ReviewDto;
import dev.aldosilva.reviewbuddy.products.domain.models.StarShareDto;
import dev.aldosilva.reviewbuddy.shared.ResourceNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;

    private final ApplicationEventPublisher events;

    ReviewService(
            ReviewRepository reviewRepository, ProductRepository productRepository, ApplicationEventPublisher events) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> listReviews(Long productId) {
        return reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(productId).stream()
                .map(this::toDto)
                .toList();
    }

    /** Average and review count per product; products without reviews are absent from the result. */
    @Transactional(readOnly = true)
    public Map<Long, RatingStatsDto> ratingStats(Collection<Long> productIds) {
        if (productIds.isEmpty()) {
            return Map.of();
        }
        var stats = new HashMap<Long, RatingStatsDto>();
        for (var totals : reviewRepository.totalsByProductIds(productIds)) {
            stats.put(
                    totals.getProductId(),
                    new RatingStatsDto(
                            average(totals.getRatingTotal(), totals.getReviewCount()), totals.getReviewCount()));
        }
        return stats;
    }

    @Transactional(readOnly = true)
    public RatingSummaryDto ratingSummary(Long productId) {
        var stats = ratingStats(List.of(productId)).getOrDefault(productId, new RatingStatsDto(null, 0L));
        var countsByStars = new HashMap<Integer, Long>();
        for (var starCount : reviewRepository.countByStars(productId)) {
            countsByStars.put(starCount.getStars(), starCount.getTotal());
        }
        var distribution = java.util.stream.IntStream.iterate(5, stars -> stars >= 1, stars -> stars - 1)
                .mapToObj(stars ->
                        new StarShareDto(stars, percent(countsByStars.getOrDefault(stars, 0L), stats.reviewCount())))
                .toList();
        return new RatingSummaryDto(stats.averageRating(), stats.reviewCount(), distribution);
    }

    private static Double average(long ratingTotal, long reviewCount) {
        return BigDecimal.valueOf(ratingTotal)
                .divide(BigDecimal.valueOf(reviewCount), 1, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private static int percent(long count, long total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * count / total);
    }

    @Transactional
    public ReviewDto createReview(CreateReviewCmd cmd) {
        var product = productRepository
                .findById(cmd.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + cmd.productId()));
        if (product.getMakerId().equals(cmd.reviewerId())) {
            throw new CannotReviewOwnProductException();
        }
        if (reviewRepository.existsByProductIdAndReviewerId(cmd.productId(), cmd.reviewerId())) {
            throw new AlreadyReviewedException();
        }
        var review = new ReviewEntity();
        review.setProductId(cmd.productId());
        review.setReviewerId(cmd.reviewerId());
        review.setRating(cmd.rating());
        review.setLiked(cmd.liked().trim());
        review.setImproved(cmd.improved().trim());
        var saved = reviewRepository.save(review);
        events.publishEvent(new ReviewCreatedEvent(cmd.productId()));
        return toDto(saved);
    }

    private ReviewDto toDto(ReviewEntity review) {
        return new ReviewDto(
                review.getId(),
                review.getProductId(),
                review.getReviewerId(),
                review.getRating(),
                review.getLiked(),
                review.getImproved(),
                review.getCreatedAt());
    }
}
