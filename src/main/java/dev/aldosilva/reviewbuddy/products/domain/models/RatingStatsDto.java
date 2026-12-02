package dev.aldosilva.reviewbuddy.products.domain.models;

/** Average (one decimal, null when unreviewed) and number of reviews of one product. */
public record RatingStatsDto(Double averageRating, long reviewCount) {}
