package dev.aldosilva.reviewbuddy.products.domain.models;

/** AI summary of a product's reviews, with the number of reviews it was generated from. */
public record ProductSummaryDto(String liked, String improved, int reviewCount) {}
