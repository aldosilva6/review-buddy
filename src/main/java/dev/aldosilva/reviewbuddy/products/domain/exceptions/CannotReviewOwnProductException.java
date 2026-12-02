package dev.aldosilva.reviewbuddy.products.domain.exceptions;

public class CannotReviewOwnProductException extends RuntimeException {
    public CannotReviewOwnProductException() {
        super("Makers cannot review their own product");
    }
}
