package name.ulbricht.gameoflife.view;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import name.ulbricht.gameoflife.model.Rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RuleConverterTest {

    private final RuleConverter converter = new RuleConverter();

    @Test
    void readsWhatItShows() {
        for (final var rule : RuleConverter.knownRules()) {
            assertEquals(rule, this.converter.fromString(this.converter.toString(rule)));
        }
        final var unnamed = Rule.parse("B1/S1");
        assertEquals("B1/S1", this.converter.toString(unnamed));
        assertEquals(unnamed, this.converter.fromString("B1/S1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"conway", "Conway (B3/S23)", "b3/s23", " B3/S23 "})
    void acceptsNameAndNotation(final String text) {
        assertEquals(Optional.of(Rule.CONWAY), RuleConverter.parse(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "B0/S23", "Conways", "B3"})
    void rejectsEverythingElse(final String text) {
        assertNull(this.converter.fromString(text));
    }
}
