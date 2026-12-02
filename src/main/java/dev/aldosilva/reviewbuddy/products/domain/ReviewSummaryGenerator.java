package dev.aldosilva.reviewbuddy.products.domain;

import java.util.List;

/** Produces an AI summary from review feedback text. Only the feedback text is handed over, never identities. */
interface ReviewSummaryGenerator {

    record Feedback(String liked, String improved) {}

    record Summary(String liked, String improved) {}

    /** @throws RuntimeException when the provider fails or the output stays invalid */
    Summary generate(List<Feedback> feedback);
}
