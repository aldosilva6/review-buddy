package dev.aldosilva.reviewbuddy.products.domain.models;

/** Share of a product's reviews that gave exactly {@code stars} stars, as a whole percentage. */
public record StarShareDto(int stars, int percent) {}
