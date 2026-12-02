package dev.aldosilva.reviewbuddy.shared;

import java.time.Duration;
import java.time.Instant;

/** Formats how long ago something happened, e.g. "3 months ago". */
public final class RelativeTime {

    private RelativeTime() {}

    public static String ago(Instant then, Instant now) {
        long seconds = Math.max(Duration.between(then, now).getSeconds(), 0);
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        if (seconds < 60) {
            return "just now";
        }
        if (minutes < 60) {
            return unit(minutes, "minute");
        }
        if (hours < 24) {
            return unit(hours, "hour");
        }
        if (days < 7) {
            return unit(days, "day");
        }
        if (days < 30) {
            return unit(days / 7, "week");
        }
        if (days < 365) {
            return unit(days / 30, "month");
        }
        return unit(days / 365, "year");
    }

    private static String unit(long value, String name) {
        return value + " " + name + (value == 1 ? "" : "s") + " ago";
    }
}
