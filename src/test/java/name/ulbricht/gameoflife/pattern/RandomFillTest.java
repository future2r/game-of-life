package name.ulbricht.gameoflife.pattern;

import java.util.Random;

import org.junit.jupiter.api.Test;

import name.ulbricht.gameoflife.model.Bounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomFillTest {

    private final Random random = new Random(1);

    @Test
    void fillsTheWholeAreaWithTheDensity() {
        final var world = RandomFill.create(new Bounds(-50, -20, 49, 79), 0.25, this.random);

        assertEquals(2_500, world.population(), 200);
        assertEquals(new Bounds(-50, -20, 49, 79), world.bounds().orElseThrow());
    }

    @Test
    void fillsOnlyTheMiddleOfALargeArea() {
        final var world = RandomFill.create(new Bounds(0, 0, 3_999, 1_999), 0.5, this.random);
        final var bounds = world.bounds().orElseThrow();

        assertEquals(RandomFill.MAX_POPULATION, world.population(), 400);
        assertEquals(2, (double) bounds.width() / bounds.height(), 0.05);
        assertEquals(2_000, (bounds.minX() + bounds.maxX()) / 2, 2);
        assertEquals(1_000, (bounds.minY() + bounds.maxY()) / 2, 2);
    }

    @Test
    void fullDensityFillsEveryCell() {
        assertEquals(6, RandomFill.create(new Bounds(1, 1, 3, 2), 1, this.random).population());
    }

    @Test
    void rejectsImpossibleDensities() {
        final var area = new Bounds(0, 0, 1, 1);

        assertThrows(IllegalArgumentException.class, () -> RandomFill.create(area, 0, this.random));
        assertThrows(IllegalArgumentException.class, () -> RandomFill.create(area, 1.1, this.random));
        assertTrue(RandomFill.create(area, 0.5, this.random).population() <= 4);
    }
}
