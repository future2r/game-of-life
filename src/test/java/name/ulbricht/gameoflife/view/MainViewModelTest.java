package name.ulbricht.gameoflife.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Worlds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainViewModelTest {

    private static final long SECOND = 1_000_000_000;

    private MainViewModel viewModel;

    @BeforeEach
    void createViewModel() {
        this.viewModel = new MainViewModel();
        this.viewModel.resizeView(400, 300);
        this.viewModel.edit(Worlds.GLIDER);
    }

    @Test
    void framesOnlyCountWhileRunning() {
        this.viewModel.handleFrame(0);
        assertShows(Worlds.GLIDER, 0);

        this.viewModel.toggleRunning();
        this.viewModel.handleFrame(SECOND);
        assertShows(Worlds.advance(Worlds.GLIDER, 1), 1);

        this.viewModel.toggleRunning();
        this.viewModel.handleFrame(3 * SECOND);
        assertShows(Worlds.advance(Worlds.GLIDER, 1), 1);
    }

    @Test
    void stepStopsTheSimulation() {
        this.viewModel.toggleRunning();
        this.viewModel.step();

        assertFalse(this.viewModel.isRunning());
        assertShows(Worlds.advance(Worlds.GLIDER, 1), 1);
    }

    @Test
    void resetStopsAndGoesBackToTheStart() {
        this.viewModel.step();
        this.viewModel.toggleRunning();
        this.viewModel.reset();

        assertFalse(this.viewModel.isRunning());
        assertShows(Worlds.GLIDER, 0);
    }

    @Test
    void clearStopsAndEmptiesTheWorld() {
        this.viewModel.toggleRunning();
        this.viewModel.clear();

        assertFalse(this.viewModel.isRunning());
        assertShows(Generation.EMPTY, 0);
    }

    @Test
    void strokeDrawsALineWithoutGaps() {
        this.viewModel.edit(Generation.EMPTY);
        this.viewModel.beginStroke(new Cell(0, 0));
        this.viewModel.continueStroke(new Cell(2, 0));
        this.viewModel.endStroke();
        this.viewModel.continueStroke(new Cell(9, 9));

        assertShows(Worlds.BLINKER, 0);
    }

    @Test
    void strokeFromALivingCellErases() {
        this.viewModel.edit(Worlds.BLINKER);
        this.viewModel.beginStroke(new Cell(2, 0));
        this.viewModel.continueStroke(new Cell(-5, 0));
        this.viewModel.endStroke();

        assertShows(Generation.EMPTY, 0);
    }

    @Test
    void drawnWorldIsTheNewStart() {
        this.viewModel.step();
        this.viewModel.beginStroke(new Cell(50, 50));
        this.viewModel.endStroke();
        final var drawn = this.viewModel.getSnapshot().generation();
        this.viewModel.step();
        this.viewModel.reset();

        assertShows(drawn, 0);
    }

    @Test
    void simulationWaitsForTheEndOfTheStroke() {
        this.viewModel.toggleRunning();
        this.viewModel.beginStroke(new Cell(50, 50));
        this.viewModel.handleFrame(SECOND);
        assertEquals(0, this.viewModel.getSnapshot().number());
        assertTrue(this.viewModel.isRunning());

        this.viewModel.endStroke();
        this.viewModel.handleFrame(2 * SECOND);
        assertEquals(1, this.viewModel.getSnapshot().number());
    }

    @Test
    void fitShowsTheWorldAndTheOriginIfItIsEmpty() {
        this.viewModel.edit(Worlds.translate(Worlds.GLIDER, 5_000, 5_000));
        this.viewModel.fitView();
        assertEquals(new Cell(5_001, 5_001), this.viewModel.getViewport().toCell(200, 150));

        this.viewModel.clear();
        assertEquals(new Cell(0, 0), this.viewModel.getViewport().toCell(200, 150));
    }

    private void assertShows(final Generation generation, final long number) {
        assertEquals(new MainViewModel.Snapshot(generation, number), this.viewModel.getSnapshot());
    }
}
