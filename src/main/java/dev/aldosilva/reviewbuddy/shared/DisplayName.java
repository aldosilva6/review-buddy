package dev.aldosilva.reviewbuddy.shared;

/** Public-facing short form of a person's name, e.g. "Priya Nair" becomes "Priya N.". */
public final class DisplayName {

    private DisplayName() {}

    public static String abbreviate(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "Anonymous";
        }
        var parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        var last = parts[parts.length - 1];
        return parts[0] + " " + last.substring(0, last.offsetByCodePoints(0, 1)).toUpperCase() + ".";
    }
}
