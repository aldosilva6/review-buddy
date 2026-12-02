package dev.aldosilva.reviewbuddy.products.domain.models;

public record CreateProductCmd(
        Long makerId,
        String name,
        String tagline,
        String description,
        String categorySlug,
        String websiteUrl,
        String coverImageUrl) {}
