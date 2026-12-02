package dev.aldosilva.reviewbuddy.products.domain.models;

import java.util.List;

/** Average is null when there are no reviews; distribution always lists 5 to 1 stars. */
public record RatingSummaryDto(Double averageRating, long reviewCount, List<StarShareDto> distribution) {}
