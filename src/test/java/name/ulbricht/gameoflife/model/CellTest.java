package name.ulbricht.gameoflife.model;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CellTest {

    private static final Cell ORIGIN = new Cell(0, 0);

    @Test
    void lineToItselfIsASingleCell() {
        assertEquals(List.of(ORIGIN), ORIGIN.lineTo(ORIGIN));
    }

    @Test
    void straightLines() {
        assertEquals(List.of(ORIGIN, new Cell(-1, 0), new Cell(-2, 0)), ORIGIN.lineTo(new Cell(-2, 0)));
        assertEquals(List.of(ORIGIN, new Cell(1, -1), new Cell(2, -2)), ORIGIN.lineTo(new Cell(2, -2)));
    }

    @Test
    void slopedLineHasNoGaps() {
        final var line = ORIGIN.lineTo(new Cell(-3, 10));

        assertEquals(11, line.size());
        assertEquals(new Cell(-3, 10), line.getLast());
        for (var index = 1; index < line.size(); index++) {
            assertTrue(Math.abs(line.get(index).x() - line.get(index - 1).x()) <= 1);
            assertEquals(1, line.get(index).y() - line.get(index - 1).y());
        }
    }
}
