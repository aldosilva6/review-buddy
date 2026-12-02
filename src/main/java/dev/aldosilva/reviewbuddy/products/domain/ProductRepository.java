package dev.aldosilva.reviewbuddy.products.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Created by aldo on Nov, 2026
 */
interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    @Query(value = """
                    select p from ProductEntity p
                    join fetch p.category c
                    where (:query is null
                           or lower(p.name) like lower(concat('%', cast(:query as string), '%')) escape '\\'
                           or lower(p.tagline) like lower(concat('%', cast(:query as string), '%')) escape '\\')
                      and (:categorySlug is null or c.slug = :categorySlug)
                    """, countQuery = """
                    select count(p) from ProductEntity p
                    where (:query is null
                           or lower(p.name) like lower(concat('%', cast(:query as string), '%')) escape '\\'
                           or lower(p.tagline) like lower(concat('%', cast(:query as string), '%')) escape '\\')
                      and (:categorySlug is null or p.category.slug = :categorySlug)
                    """)
    Page<ProductEntity> search(
            @Param("query") String query, @Param("categorySlug") String categorySlug, Pageable pageable);
}
