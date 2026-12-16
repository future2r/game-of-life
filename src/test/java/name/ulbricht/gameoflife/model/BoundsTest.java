package name.ulbricht.gameoflife.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoundsTest {

    @Test
    void sizeIncludesBothLimits() {
        final var bounds = new Bounds(-2, 5, 3, 5);

        assertEquals(6, bounds.width());
        assertEquals(1, bounds.height());
    }

    @Test
    void rejectsSwappedLimits() {
        assertThrows(IllegalArgumentException.class, () -> new Bounds(1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Bounds(0, 1, 0, 0));
    }
}
