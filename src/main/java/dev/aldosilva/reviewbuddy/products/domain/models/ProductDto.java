package dev.aldosilva.reviewbuddy.products.domain.models;

import java.time.Instant;

/**
 * Created by aldo on Nov, 2026
 */
public record ProductDto(
        Long id,
        Long makerId,
        String name,
        String tagline,
        String description,
        CategoryDto category,
        String websiteUrl,
        String coverImageUrl,
        Instant createdAt,
        Double averageRating,
        long reviewCount) {}
