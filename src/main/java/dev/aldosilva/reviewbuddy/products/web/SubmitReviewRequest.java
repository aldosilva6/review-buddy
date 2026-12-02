package dev.aldosilva.reviewbuddy.products.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

record SubmitReviewRequest(
        @NotNull(message = "Please choose a rating from 1 to 5") @Min(value = 1, message = "Rating must be between 1 and 5") @Max(value = 5, message = "Rating must be between 1 and 5") Integer rating,

        @NotBlank(message = "Tell the maker what you liked") String liked,

        @NotBlank(message = "Tell the maker what could be improved") String improved) {}
