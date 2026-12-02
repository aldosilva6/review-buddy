package dev.aldosilva.reviewbuddy.products.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.aldosilva.reviewbuddy.products.domain.ReviewSummaryGenerator.Feedback;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

/** The chat model is stubbed; no OpenAI access is needed. */
class OpenAiReviewSummaryGeneratorTest {

    private static final String VALID = "{\"liked\":\"Fast and simple\",\"improved\":\"Needs dark mode\"}";

    private static ChatResponse reply(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }

    @Test
    void returnsStructuredSummaryAndSendsOnlyFeedbackText() {
        var prompts = new ArrayList<String>();
        ChatModel model = prompt -> {
            prompts.add(prompt.getContents());
            return reply(VALID);
        };

        var summary =
                new OpenAiReviewSummaryGenerator(model).generate(List.of(new Feedback("Great speed", "More themes")));

        assertThat(summary).isEqualTo(new ReviewSummaryGenerator.Summary("Fast and simple", "Needs dark mode"));
        assertThat(prompts)
                .singleElement()
                .satisfies(p -> assertThat(p).contains("Great speed").contains("More themes"));
    }

    @Test
    void retriesInvalidOutputTwiceThenFails() {
        var calls = new AtomicInteger();
        ChatModel model = prompt -> {
            calls.incrementAndGet();
            return reply("not json at all");
        };

        assertThatThrownBy(() -> new OpenAiReviewSummaryGenerator(model).generate(List.of(new Feedback("a", "b"))))
                .isInstanceOf(RuntimeException.class);
        assertThat(calls).hasValue(3);
    }

    @Test
    void recoversWhenRetryReturnsValidOutput() {
        var calls = new AtomicInteger();
        ChatModel model = prompt -> reply(calls.incrementAndGet() < 3 ? "{\"liked\":1}" : VALID);

        var summary = new OpenAiReviewSummaryGenerator(model).generate(List.of(new Feedback("a", "b")));

        assertThat(summary.liked()).isEqualTo("Fast and simple");
        assertThat(calls).hasValue(3);
    }

    @Test
    void providerFailureIsNotRetried() {
        var calls = new AtomicInteger();
        ChatModel model = prompt -> {
            calls.incrementAndGet();
            throw new IllegalStateException("provider down");
        };

        assertThatThrownBy(() -> new OpenAiReviewSummaryGenerator(model).generate(List.of(new Feedback("a", "b"))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(calls).hasValue(1);
    }
}
