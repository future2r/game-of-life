package name.ulbricht.gameoflife.pattern;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Worlds;
import name.ulbricht.gameoflife.pattern.PatternLibrary.Category;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Every pattern has to behave as its category promises.
class PatternLibraryTest {

    static Stream<String> allIds() {
        return Stream.of(Category.values()).flatMap(category -> category.ids().stream());
    }

    static Stream<String> stillLifes() {
        return Category.STILL_LIFES.ids().stream();
    }

    @ParameterizedTest
    @MethodSource("allIds")
    void fileIsCompleteAndConsistent(final String id) {
        final var pattern = PatternLibrary.load(id);

        assertEquals(Rule.CONWAY, pattern.rule());
        assertFalse(pattern.name().isEmpty());
        final var bounds = pattern.cells().bounds().orElseThrow();
        assertEquals(0, bounds.minX());
        assertEquals(0, bounds.minY());
    }

    @ParameterizedTest
    @MethodSource("stillLifes")
    void stillLifesNeverChange(final String id) {
        final var cells = cellsOf(id);

        assertEquals(cells, cells.next(Rule.CONWAY));
    }

    @ParameterizedTest
    @CsvSource({"blinker, 2", "toad, 2", "beacon, 2", "clock, 2", "pulsar, 3", "figure-eight, 8",
        "koks-galaxy, 8", "pentadecathlon, 15"})
    void oscillatorsHaveTheirPeriod(final String id, final int period) {
        assertTrue(Category.OSCILLATORS.ids().contains(id));
        final var start = cellsOf(id);
        for (var step = 1; step < period; step++) {
            assertNotEquals(start, Worlds.advance(start, step));
        }
        assertEquals(start, Worlds.advance(start, period));
    }

    @ParameterizedTest
    @CsvSource({"glider, 4", "lightweight-spaceship, 4", "middleweight-spaceship, 4", "heavyweight-spaceship, 4",
        "copperhead, 10"})
    void spaceshipsMove(final String id, final int period) {
        assertTrue(Category.SPACESHIPS.ids().contains(id));
        final var start = cellsOf(id);
        final var end = Worlds.advance(start, period);
        final var bounds = end.bounds().orElseThrow();

        assertNotEquals(start, end);
        assertEquals(start, end.translate(-bounds.minX(), -bounds.minY()));
    }

    @ParameterizedTest
    @CsvSource({"gosper-glider-gun, 30", "simkin-glider-gun, 120"})
    void gunsEmitOneGliderPerPeriod(final String id, final int period) {
        assertTrue(Category.GUNS.ids().contains(id));
        // the first glider may still be forming at the beginning
        final var later = Worlds.advance(cellsOf(id), 2 * period);

        assertEquals(later.population() + 5 * 3, Worlds.advance(later, 3 * period).population());
    }

    @ParameterizedTest
    @CsvSource({"r-pentomino, 1103, 116", "acorn, 5206, 633", "diehard, 130, 0", "pi-heptomino, 173, 55",
        "thunderbird, 243, 46"})
    void methuselahsSettleWhenExpected(final String id, final int lifespan, final int population) {
        assertTrue(Category.METHUSELAHS.ids().contains(id));

        var settled = Worlds.advance(cellsOf(id), lifespan);
        for (var step = 0; step < 60; step++) {
            assertEquals(population, settled.population());
            settled = settled.next(Rule.CONWAY);
        }
    }

    @Test
    void everyPatternIsCoveredHere() {
        assertEquals(8, Category.OSCILLATORS.ids().size());
        assertEquals(5, Category.SPACESHIPS.ids().size());
        assertEquals(2, Category.GUNS.ids().size());
        assertEquals(5, Category.METHUSELAHS.ids().size());
    }

    @Test
    void unknownPatternIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PatternLibrary.load("unknown"));
    }

    private static Generation cellsOf(final String id) {
        return PatternLibrary.load(id).cells();
    }
}
