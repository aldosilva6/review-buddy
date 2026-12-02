package dev.aldosilva.reviewbuddy.products.domain;

import dev.aldosilva.reviewbuddy.products.domain.exceptions.AlreadyReviewedException;
import dev.aldosilva.reviewbuddy.products.domain.exceptions.CannotReviewOwnProductException;
import dev.aldosilva.reviewbuddy.products.domain.models.CreateReviewCmd;
import dev.aldosilva.reviewbuddy.products.domain.models.ReviewDto;
import dev.aldosilva.reviewbuddy.shared.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;

    ReviewService(ReviewRepository reviewRepository, ProductRepository productRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ReviewDto> listReviews(Long productId) {
        return reviewRepository.findByProductIdOrderByCreatedAtDescIdDesc(productId).stream()
                .map(this::toDto)
                .toList();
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
