package dev.aldosilva.reviewbuddy.products.domain;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {

    List<ReviewEntity> findByProductIdOrderByCreatedAtDescIdDesc(Long productId);

    boolean existsByProductIdAndReviewerId(Long productId, Long reviewerId);
}
