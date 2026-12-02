package dev.aldosilva.reviewbuddy.products.domain.models;

public record CreateReviewCmd(Long productId, Long reviewerId, int rating, String liked, String improved) {}
