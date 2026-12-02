package dev.aldosilva.reviewbuddy.products.domain.models;

import java.time.Instant;

public record ReviewDto(
        Long id, Long productId, Long reviewerId, int rating, String liked, String improved, Instant createdAt) {}
