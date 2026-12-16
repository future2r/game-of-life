package name.ulbricht.gameoflife.model;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleTest {

    @Test
    void parsesConway() {
        assertEquals(Rule.CONWAY, Rule.parse("B3/S23"));
    }

    @Test
    void ignoresCaseAndSurroundingSpace() {
        assertEquals(Rule.CONWAY, Rule.parse(" b3/s23 "));
    }

    @Test
    void parsesEmptyParts() {
        assertEquals(new Rule(Set.of(2), Set.of()), Rule.parse("B2/S"));
        assertEquals(new Rule(Set.of(), Set.of(1)), Rule.parse("B/S1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"B3/S23", "B36/S23", "B2/S", "B3678/S34678", "B3/S012345678"})
    void formatsWhatItParses(final String notation) {
        assertEquals(notation, Rule.parse(notation).toString());
    }

    @Test
    void formatsInAscendingOrder() {
        assertEquals("B36/S23", Rule.parse("B63/S32").toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "B3", "B3S23", "23/3", "B9/S23", "B3/S23x", "Conway"})
    void rejectsOtherNotations(final String notation) {
        assertThrows(IllegalArgumentException.class, () -> Rule.parse(notation));
    }

    @Test
    void rejectsBirthWithoutNeighbors() {
        final var exception = assertThrows(IllegalArgumentException.class, () -> Rule.parse("B03/S23"));

        assertTrue(exception.getMessage().contains("B0"));
    }

    @Test
    void rejectsImpossibleNeighborCounts() {
        assertThrows(IllegalArgumentException.class, () -> new Rule(Set.of(9), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new Rule(Set.of(), Set.of(-1)));
    }
}
