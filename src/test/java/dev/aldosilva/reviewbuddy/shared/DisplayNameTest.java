package dev.aldosilva.reviewbuddy.shared;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class DisplayNameTest {

    @ParameterizedTest
    @CsvSource({
        "Priya Nair, Priya N.",
        "  Marcus   Tan  , Marcus T.",
        "Ana Maria de Souza, Ana S.",
        "Madonna, Madonna",
        "élan ångström, élan Å."
    })
    void abbreviatesToFirstNameAndLastInitial(String full, String expected) {
        assertThat(DisplayName.abbreviate(full)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void missingNamesBecomeAnonymous(String name) {
        assertThat(DisplayName.abbreviate(name)).isEqualTo("Anonymous");
    }
}
