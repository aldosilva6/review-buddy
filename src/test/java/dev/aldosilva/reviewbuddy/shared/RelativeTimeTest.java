package dev.aldosilva.reviewbuddy.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RelativeTimeTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    @ParameterizedTest
    @CsvSource({
        "30s, just now",
        "1m, 1 minute ago",
        "59m, 59 minutes ago",
        "1h, 1 hour ago",
        "23h, 23 hours ago",
        "1d, 1 day ago",
        "6d, 6 days ago",
        "7d, 1 week ago",
        "14d, 2 weeks ago",
        "30d, 1 month ago",
        "90d, 3 months ago",
        "365d, 1 year ago",
        "800d, 2 years ago"
    })
    void formatsElapsedTime(String elapsed, String expected) {
        long value = Long.parseLong(elapsed.substring(0, elapsed.length() - 1));
        var duration = switch (elapsed.charAt(elapsed.length() - 1)) {
            case 's' -> Duration.ofSeconds(value);
            case 'm' -> Duration.ofMinutes(value);
            case 'h' -> Duration.ofHours(value);
            default -> Duration.ofDays(value);
        };

        assertThat(RelativeTime.ago(NOW.minus(duration), NOW)).isEqualTo(expected);
    }

    @org.junit.jupiter.api.Test
    void futureTimestampIsTreatedAsJustNow() {
        assertThat(RelativeTime.ago(NOW.plusSeconds(500), NOW)).isEqualTo("just now");
    }
}
