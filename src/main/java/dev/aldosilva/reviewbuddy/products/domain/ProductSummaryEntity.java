package dev.aldosilva.reviewbuddy.products.domain;

import dev.aldosilva.reviewbuddy.shared.BaseEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "product_summaries")
class ProductSummaryEntity extends BaseEntity {

    protected ProductSummaryEntity() {}

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "product_summary_id_generator")
    @SequenceGenerator(name = "product_summary_id_generator", sequenceName = "product_summary_id_seq")
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "liked_summary", nullable = false)
    private String likedSummary;

    @Column(name = "improved_summary", nullable = false)
    private String improvedSummary;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public String getLikedSummary() {
        return likedSummary;
    }

    public String getImprovedSummary() {
        return improvedSummary;
    }

    public int getReviewCount() {
        return reviewCount;
    }
}
