package dev.aldosilva.reviewbuddy.products.domain.exceptions;

public class AlreadyReviewedException extends RuntimeException {
    public AlreadyReviewedException() {
        super("This product has already been reviewed by the user");
    }
}
