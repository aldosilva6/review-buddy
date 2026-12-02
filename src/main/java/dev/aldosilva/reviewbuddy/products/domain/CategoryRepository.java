package dev.aldosilva.reviewbuddy.products.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Created by aldo on Nov, 2026
 */
interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {

    @Query("select c from CategoryEntity c order by c.name")
    List<CategoryEntity> findAllOrderByName();

    Optional<CategoryEntity> findBySlug(String slug);
}
