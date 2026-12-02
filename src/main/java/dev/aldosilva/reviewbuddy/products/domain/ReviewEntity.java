package dev.aldosilva.reviewbuddy.products.domain;

import dev.aldosilva.reviewbuddy.shared.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "reviews")
class ReviewEntity extends BaseEntity {

    protected ReviewEntity() {}

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "review_id_generator")
    @SequenceGenerator(name = "review_id_generator", sequenceName = "review_id_seq")
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "reviewer_id", nullable = false)
    private Long reviewerId;

    @Column(nullable = false)
    private int rating;

    @Column(nullable = false)
    private String liked;

    @Column(nullable = false)
    private String improved;

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getLiked() {
        return liked;
    }

    public void setLiked(String liked) {
        this.liked = liked;
    }

    public String getImproved() {
        return improved;
    }

    public void setImproved(String improved) {
        this.improved = improved;
    }
}
