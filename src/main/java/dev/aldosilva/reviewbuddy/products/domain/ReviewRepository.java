package dev.aldosilva.reviewbuddy.products.domain;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

    interface RatingTotals {
        Long getProductId();

        Long getReviewCount();

        Long getRatingTotal();
    }

    interface StarCount {
        Integer getStars();

        Long getTotal();
    }

    List<ReviewEntity> findByProductIdOrderByCreatedAtDescIdDesc(Long productId);

    boolean existsByProductIdAndReviewerId(Long productId, Long reviewerId);

    @Query("""
                    select r.productId as productId, count(r) as reviewCount, sum(r.rating) as ratingTotal
                    from ReviewEntity r
                    where r.productId in :productIds
                    group by r.productId
                    """)
    List<RatingTotals> totalsByProductIds(@Param("productIds") Collection<Long> productIds);

    @Query("""
                    select r.rating as stars, count(r) as total
                    from ReviewEntity r
                    where r.productId = :productId
                    group by r.rating
                    """)
    List<StarCount> countByStars(@Param("productId") Long productId);
}
