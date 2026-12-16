package name.ulbricht.gameoflife.view;

import org.junit.jupiter.api.Test;

import name.ulbricht.gameoflife.model.Bounds;
import name.ulbricht.gameoflife.model.Cell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewportTest {

    private static final double DELTA = 1e-9;

    /// The world position (0, 0) is in the center of 200 x 100 pixels.
    private static final Viewport VIEWPORT = new Viewport(0, 0, 10, 200, 100);

    @Test
    void convertsScreenPositionsToCells() {
        assertEquals(new Cell(0, 0), VIEWPORT.toCell(100, 50));
        assertEquals(new Cell(-1, -1), VIEWPORT.toCell(99.9, 49.9));
        assertEquals(new Cell(-10, -5), VIEWPORT.toCell(0, 0));
    }

    @Test
    void convertsCellsToScreenPositions() {
        assertEquals(100, VIEWPORT.toScreenX(0), DELTA);
        assertEquals(30, VIEWPORT.toScreenY(-2), DELTA);
    }

    @Test
    void limitsTheCellSize() {
        assertEquals(Viewport.MAX_CELL_SIZE, VIEWPORT.zoomed(1_000).cellSize());
        assertEquals(Viewport.MIN_CELL_SIZE, VIEWPORT.zoomed(0.1).cellSize());
    }

    @Test
    void keepsTheCenterWhenResized() {
        final var resized = VIEWPORT.resized(400, 300);

        assertEquals(200, resized.toScreenX(0), DELTA);
        assertEquals(150, resized.toScreenY(0), DELTA);
    }

    @Test
    void contentFollowsTheDrag() {
        final var dragged = VIEWPORT.dragged(15, -7);

        assertEquals(VIEWPORT.toScreenX(3) + 15, dragged.toScreenX(3), DELTA);
        assertEquals(VIEWPORT.toScreenY(3) - 7, dragged.toScreenY(3), DELTA);
    }

    @Test
    void zoomKeepsTheAnchor() {
        final var zoomed = VIEWPORT.zoomed(25, 130, 20);

        assertEquals(25, zoomed.cellSize());
        assertEquals(130, zoomed.toScreenX(3), DELTA);
        assertEquals(20, zoomed.toScreenY(-3), DELTA);
    }

    @Test
    void zoomAtTheLimitDoesNotMove() {
        final var largest = VIEWPORT.zoomed(Viewport.MAX_CELL_SIZE);

        assertEquals(largest, largest.zoomed(1_000, 10, 10));
    }

    @Test
    void fittedAreaIsCenteredAndVisible() {
        final var fitted = VIEWPORT.fitted(new Bounds(100, 200, 135, 208));

        assertEquals(100, (fitted.toScreenX(100) + fitted.toScreenX(136)) / 2, DELTA);
        assertEquals(50, (fitted.toScreenY(200) + fitted.toScreenY(209)) / 2, DELTA);
        assertTrue(fitted.toScreenX(100) > 0);
        assertTrue(fitted.toScreenY(200) > 0);
    }
}
