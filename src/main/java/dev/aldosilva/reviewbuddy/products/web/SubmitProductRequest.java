package dev.aldosilva.reviewbuddy.products.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record SubmitProductRequest(
        @NotBlank(message = "Product name is required") String name,

        @NotBlank(message = "Tagline is required") @Size(max = 100, message = "Tagline must be at most 100 characters") String tagline,

        @NotBlank(message = "Website URL is required") @Pattern(regexp = "^https?://\\S+$", message = "Enter a valid http(s) URL")
        String url,

        @NotBlank(message = "Category is required") String category,

        @NotBlank(message = "Description is required") String description,

        @Pattern(regexp = "^(https?://\\S+)?$", message = "Enter a valid http(s) URL")
        String cover) {}
