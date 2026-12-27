package name.ulbricht.gameoflife.view;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javafx.scene.control.Button;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Worlds;

import static name.ulbricht.gameoflife.view.FxToolkit.callOnFxThread;
import static name.ulbricht.gameoflife.view.FxToolkit.runOnFxThread;
import static name.ulbricht.gameoflife.view.TestWindow.withShownWindow;
import static name.ulbricht.gameoflife.view.TestWindow.withWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Controls the simulation with buttons, keys and sliders.
@ExtendWith(FxToolkit.class)
class SimulationControlsTest {

    @Test
    void startsWithTheGosperGliderGun() throws Exception {
        withWindow(window -> {
            window.viewModel().showInitialPattern();
            assertEquals(36, window.generation().population());
            assertFalse(window.viewModel().isRunning());
            assertEquals("Game of Life", window.title());
        });
    }

    @Test
    void buttonsControlTheSimulation() throws Exception {
        withWindow(window -> {
            window.viewModel().edit(Worlds.GLIDER);
            window.<Button>control("stepButton").fire();
            assertEquals("Generation: 1", window.text("generationLabel"));
            window.<Button>control("resetButton").fire();
            assertEquals("Generation: 0", window.text("generationLabel"));

            final var runButton = window.<Button>control("runButton");
            assertEquals("Start", runButton.getAccessibleText());
            runButton.fire();
            assertTrue(window.viewModel().isRunning());
            assertEquals("Stop", runButton.getAccessibleText());
            runButton.fire();
            assertFalse(window.viewModel().isRunning());

            window.<Button>control("newButton").fire();
            assertEquals(Generation.EMPTY, window.generation());
        });
    }

    @Test
    void keysControlTheSimulation() throws Exception {
        withShownWindow(window -> {
            window.viewModel().edit(Worlds.GLIDER);
            window.worldView().requestFocus();
            window.type(KeyCode.PERIOD);
            assertEquals(1, window.viewModel().getSnapshot().number());
            window.type(KeyCode.HOME);
            assertEquals(0, window.viewModel().getSnapshot().number());
            window.type(KeyCode.SPACE);
            assertTrue(window.viewModel().isRunning());
            window.type(KeyCode.SPACE);
            assertFalse(window.viewModel().isRunning());
            window.type(KeyCode.G);
            assertFalse(window.viewModel().gridVisibleProperty().get());
            window.viewModel().dragView(9_999, 0);
            window.type(KeyCode.F);
            assertEquals(new Cell(1, 1), window.viewModel().getViewport()
                    .toCell(window.worldView().getWidth() / 2, window.worldView().getHeight() / 2));
        });
    }

    @Test
    void textFieldsKeepTheirKeys() throws Exception {
        withShownWindow(window -> {
            window.viewModel().edit(Worlds.GLIDER);
            for (final var field : List.of(window.library().getSearchField(), window.ruleField())) {
                field.requestFocus();
                for (final var key : List.of(KeyCode.SPACE, KeyCode.PERIOD, KeyCode.HOME, KeyCode.G, KeyCode.F)) {
                    window.type(key);
                }
            }
            assertEquals(0, window.viewModel().getSnapshot().number());
            assertFalse(window.viewModel().isRunning());
            assertTrue(window.viewModel().gridVisibleProperty().get());
        });
    }

    @Test
    void runningSimulationMovesOnByItself() throws Exception {
        final var moved = new CompletableFuture<Void>();
        final var window = callOnFxThread(TestWindow::new);
        runOnFxThread(() -> {
            window.viewModel().edit(Worlds.GLIDER);
            window.viewModel().snapshotProperty().subscribe(snapshot -> {
                if (snapshot.number() > 0) {
                    moved.complete(null);
                }
            });
            window.<Button>control("runButton").fire();
        });
        moved.get(30, TimeUnit.SECONDS);
        runOnFxThread(() -> window.<Button>control("runButton").fire());
    }

    @Test
    void speedSliderSetsWholeGenerationsPerSecond() throws Exception {
        withWindow(window -> {
            window.<Slider>control("speedSlider").setValue(60);
            assertEquals(60, window.viewModel().speedProperty().get());
            assertEquals("60/s", window.text("speedLabel"));
        });
    }
}
