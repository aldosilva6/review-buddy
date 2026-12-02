package dev.aldosilva.reviewbuddy.products.domain;

/** Published inside the review transaction; listeners run after it commits. */
record ReviewCreatedEvent(Long productId) {}
