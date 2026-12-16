package name.ulbricht.gameoflife.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import static name.ulbricht.gameoflife.model.Worlds.advance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenerationTest {

    @Test
    void emptyWorldStaysEmpty() {
        assertEquals(Generation.EMPTY, Generation.EMPTY.next(Rule.CONWAY));
        assertEquals(Optional.empty(), Generation.EMPTY.bounds());
    }

    @Test
    void blockIsStable() {
        final var block = Worlds.of("""
                OO
                OO
                """);

        assertEquals(block, block.next(Rule.CONWAY));
    }

    @Test
    void blinkerHasPeriodTwo() {
        assertNotEquals(Worlds.BLINKER, advance(Worlds.BLINKER, 1));
        assertEquals(Worlds.BLINKER, advance(Worlds.BLINKER, 2));
    }

    @Test
    void gliderMovesDiagonallyInFourGenerations() {
        assertEquals(Worlds.GLIDER.translate(1, 1), advance(Worlds.GLIDER, 4));
    }

    @Test
    void negativeCoordinatesBehaveLikePositiveOnes() {
        final var far = Worlds.GLIDER.translate(-1_000_000, -2);

        assertEquals(far.translate(1, 1), advance(far, 4));
    }

    @Test
    void gosperGunEmitsAGliderEveryThirtyGenerations() {
        final var gun = Worlds.GOSPER_GLIDER_GUN;

        assertEquals(36, gun.population());
        assertEquals(36 + 5, advance(gun, 30).population());
        assertEquals(36 + 10 * 5, advance(gun, 300).population());
    }

    @Test
    void rPentominoSettlesWithKnownPopulation() {
        assertEquals(116, advance(Worlds.R_PENTOMINO, 1103).population());
    }

    @Test
    void highLifeCellIsBornWithSixNeighbors() {
        final var world = Worlds.of("""
                OOO
                ...
                OOO
                """);
        final var center = new Cell(1, 1);

        assertTrue(world.next(Rule.parse("B36/S23")).isAlive(center));
        assertFalse(world.next(Rule.CONWAY).isAlive(center));
    }

    @Test
    void lonelyCellSurvivesIfTheRuleAllowsIt() {
        final var lonely = Worlds.of("O");

        assertEquals(lonely, lonely.next(Rule.parse("B3/S0")));
        assertEquals(Generation.EMPTY, lonely.next(Rule.CONWAY));
    }

    @Test
    void translateMovesEveryCell() {
        final var world = Generation.of(List.of(new Cell(0, 0), new Cell(2, 1)));

        assertEquals(Generation.of(List.of(new Cell(-3, 5), new Cell(-1, 6))), world.translate(-3, 5));
    }

    @Test
    void boundsEncloseAllCells() {
        final var world = Generation.of(List.of(new Cell(-3, 2), new Cell(4, -1)));

        assertEquals(Optional.of(new Bounds(-3, -1, 4, 2)), world.bounds());
    }

    @Test
    void editingLeavesTheOriginalUnchanged() {
        final var cell = new Cell(0, 1);

        final var added = Worlds.BLINKER.with(List.of(cell, new Cell(0, 0)));
        assertEquals(4, added.population());
        assertTrue(added.isAlive(cell));
        assertEquals(Worlds.BLINKER, added.without(List.of(cell, new Cell(9, 9))));
        assertEquals(3, Worlds.BLINKER.population());
    }

    @Test
    void copiesAndProtectsItsCells() {
        final var cells = new ArrayList<>(List.of(new Cell(0, 0)));
        final var world = Generation.of(cells);
        cells.clear();

        assertEquals(1, world.population());
        assertThrows(UnsupportedOperationException.class, () -> world.cells().clear());
    }
}
