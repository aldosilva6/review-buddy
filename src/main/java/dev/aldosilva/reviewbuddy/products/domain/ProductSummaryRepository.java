package dev.aldosilva.reviewbuddy.products.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ProductSummaryRepository extends JpaRepository<ProductSummaryEntity, Long> {

    Optional<ProductSummaryEntity> findByProductId(Long productId);

    /**
     * Inserts the summary or replaces the stored one, unless the stored one was generated from more reviews, so a
     * slower, older snapshot can never overwrite a newer one.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
                    insert into product_summaries (product_id, liked_summary, improved_summary, review_count)
                    values (:productId, :liked, :improved, :reviewCount)
                    on conflict (product_id) do update
                        set liked_summary = excluded.liked_summary,
                            improved_summary = excluded.improved_summary,
                            review_count = excluded.review_count,
                            updated_at = CURRENT_TIMESTAMP,
                            version = product_summaries.version + 1
                        where product_summaries.review_count <= excluded.review_count
                    """, nativeQuery = true)
    int saveIfNotOlder(
            @Param("productId") Long productId,
            @Param("liked") String liked,
            @Param("improved") String improved,
            @Param("reviewCount") int reviewCount);
}
