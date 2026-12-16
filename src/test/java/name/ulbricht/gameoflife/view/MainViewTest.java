package name.ulbricht.gameoflife.view;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import javafx.application.Platform;
import javafx.event.EventType;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.stage.Stage;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Worlds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Operates the content of the main window. JavaFX runs on its headless platform (`test.jvm.options` in the
/// POM), so the tests need no display and open no window.
class MainViewTest {

    private static final int WIDTH = 1100;
    private static final int HEIGHT = 720;

    private static Locale defaultLocale;

    @BeforeAll
    static void startToolkit() throws Exception {
        defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.US);
        final var started = new CompletableFuture<Void>();
        // closing a window must not end JavaFX for the tests that follow
        Platform.setImplicitExit(false);
        Platform.startup(() -> started.complete(null));
        started.get(30, TimeUnit.SECONDS);
    }

    @AfterAll
    static void restoreLocale() {
        Locale.setDefault(defaultLocale);
    }

    @Test
    void leftButtonDrawsAndErases() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.press(MouseButton.PRIMARY, new Cell(0, 0));
            window.drag(MouseButton.PRIMARY, new Cell(2, 0));
            window.release(MouseButton.PRIMARY, new Cell(2, 0));
            assertEquals(Worlds.BLINKER, window.generation());
            assertEquals("Population: 3", window.text("populationLabel"));
            assertEquals("Extent: 3 × 1", window.text("extentLabel"));

            window.press(MouseButton.PRIMARY, new Cell(1, 0));
            window.release(MouseButton.PRIMARY, new Cell(1, 0));
            assertEquals(2, window.generation().population());
            return null;
        });
    }

    @Test
    void rightButtonMovesTheWorldWithoutChangingIt() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var before = window.viewModel.getViewport().toCell(300, 200);
            window.fire(MouseEvent.MOUSE_PRESSED, MouseButton.SECONDARY, 300, 200);
            window.fire(MouseEvent.MOUSE_DRAGGED, MouseButton.SECONDARY, 450, 170);
            window.fire(MouseEvent.MOUSE_RELEASED, MouseButton.SECONDARY, 450, 170);

            assertEquals(before, window.viewModel.getViewport().toCell(450, 170));
            assertEquals(Generation.EMPTY, window.generation());
            return null;
        });
    }

    @Test
    void wheelAndSliderShowTheSameZoom() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var slider = window.<Slider>control("zoomSlider");
            final var before = window.viewModel.getViewport();
            final var pointer = window.worldView.localToScene(100, 100);
            window.worldView.fireEvent(new ScrollEvent(ScrollEvent.SCROLL, pointer.getX(), pointer.getY(), 0, 0,
                    false, false, false, false, false, false, 0, 40, 0, 40,
                    ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                    ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null));
            final var zoomed = window.viewModel.getViewport();
            assertTrue(zoomed.cellSize() > before.cellSize());
            assertEquals(before.toCell(100, 100), zoomed.toCell(100, 100));
            assertEquals(zoomed.cellSize(), Math.exp(slider.getValue()), 1e-9);

            slider.setValue(slider.getMax());
            assertEquals(Viewport.MAX_CELL_SIZE, window.viewModel.getViewport().cellSize(), 1e-9);
            assertEquals("40×", window.text("zoomLabel"));
            slider.setValue(slider.getMin());
            assertEquals(Viewport.MIN_CELL_SIZE, window.viewModel.getViewport().cellSize(), 1e-9);
            return null;
        });
    }

    @Test
    void buttonsControlTheSimulation() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.GLIDER);
            window.<Button>control("stepButton").fire();
            assertEquals("Generation: 1", window.text("generationLabel"));
            window.<Button>control("resetButton").fire();
            assertEquals("Generation: 0", window.text("generationLabel"));

            final var runButton = window.<Button>control("runButton");
            assertEquals("Start", runButton.getAccessibleText());
            runButton.fire();
            assertTrue(window.viewModel.isRunning());
            assertEquals("Stop", runButton.getAccessibleText());
            runButton.fire();
            assertFalse(window.viewModel.isRunning());

            window.<Button>control("newButton").fire();
            assertEquals(Generation.EMPTY, window.generation());
            return null;
        });
    }

    @Test
    void keysControlTheSimulation() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.GLIDER);
            // the keys of the menus work only in a window that is shown; here it is a headless one
            final var stage = new Stage();
            stage.setScene(window.scene);
            stage.show();
            try {
                window.worldView.requestFocus();
                window.type(KeyCode.PERIOD);
                assertEquals(1, window.viewModel.getSnapshot().number());
                window.type(KeyCode.HOME);
                assertEquals(0, window.viewModel.getSnapshot().number());
                window.type(KeyCode.SPACE);
                assertTrue(window.viewModel.isRunning());
                window.type(KeyCode.SPACE);
                assertFalse(window.viewModel.isRunning());
                window.type(KeyCode.G);
                assertFalse(window.viewModel.gridVisibleProperty().get());
                window.viewModel.dragView(9_999, 0);
                window.type(KeyCode.F);
                assertEquals(new Cell(1, 1), window.viewModel.getViewport()
                        .toCell(window.worldView.getWidth() / 2, window.worldView.getHeight() / 2));
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void speedSliderSetsWholeGenerationsPerSecond() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.<Slider>control("speedSlider").setValue(60);
            assertEquals(60, window.viewModel.speedProperty().get());
            assertEquals("60/s", window.text("speedLabel"));
            return null;
        });
    }

    @Test
    void drawsCellsAndGridInTheColorsOfTheStyleSheet() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.of("O"));
            window.layout();
            final var image = window.scene.snapshot(null);
            assertEquals(0xff1f6fb5, window.colorInCell(image, new Cell(0, 0)));
            assertEquals(0xfffbfbfb, window.colorInCell(image, new Cell(1, 0)));

            final var background = 0xfffbfbfb;
            final var corner = window.positionOf(new Cell(3, 3), 0);
            assertNotEquals(background, image.getPixelReader().getArgb((int) corner[0], (int) corner[1]));
            window.<CheckMenuItem>control("gridMenuItem").setSelected(false);
            window.layout();
            assertEquals(background, window.scene.snapshot(null).getPixelReader()
                    .getArgb((int) corner[0], (int) corner[1]));
            return null;
        });
    }

    /// Renders the window as a PNG file to look at it:
    /// `mvnw test -Dtest=MainViewTest -Dscreenshot=target/screenshot.png`.
    @Test
    @EnabledIfSystemProperty(named = "screenshot", matches = ".+")
    void renderScreenshot() throws Exception {
        final var file = Path.of(System.getProperty("screenshot")).toAbsolutePath();
        Files.createDirectories(file.getParent());
        final var image = onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.advance(Worlds.GOSPER_GLIDER_GUN, 100));
            window.viewModel.fitView();
            window.layout();
            return window.scene.snapshot(null);
        });
        write(image, file);
    }

    private static <T> T onFxThread(final Callable<T> action) throws Exception {
        final var result = new CompletableFuture<T>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (final Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result.get(60, TimeUnit.SECONDS);
    }

    private static void write(final WritableImage image, final Path file) throws Exception {
        final var width = (int) image.getWidth();
        final var height = (int) image.getHeight();
        final var buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (var y = 0; y < height; y++) {
            for (var x = 0; x < width; x++) {
                buffered.setRGB(x, y, image.getPixelReader().getArgb(x, y));
            }
        }
        ImageIO.write(buffered, "png", file.toFile());
    }

    /// The content of the main window in a scene that is never shown.
    private static final class Window {

        private final MainViewModel viewModel;
        private final Scene scene;
        private final WorldView worldView;
        private final FXMLLoader loader = MainView.createLoader();

        Window() throws Exception {
            final Parent root = this.loader.load();
            this.scene = new Scene(root, WIDTH, HEIGHT);
            this.viewModel = control("viewModel");
            this.worldView = control("worldView");
            layout();
        }

        void layout() {
            this.scene.getRoot().applyCss();
            this.scene.getRoot().layout();
        }

        Generation generation() {
            return this.viewModel.getSnapshot().generation();
        }

        @SuppressWarnings("unchecked")
        <T> T control(final String id) {
            return (T) this.loader.getNamespace().get(id);
        }

        String text(final String id) {
            return this.<Label>control(id).getText();
        }

        void press(final MouseButton button, final Cell cell) {
            fire(MouseEvent.MOUSE_PRESSED, button, cell);
        }

        void drag(final MouseButton button, final Cell cell) {
            fire(MouseEvent.MOUSE_DRAGGED, button, cell);
        }

        void release(final MouseButton button, final Cell cell) {
            fire(MouseEvent.MOUSE_RELEASED, button, cell);
        }

        void fire(final EventType<MouseEvent> type, final MouseButton button, final double x, final double y) {
            // new events take their position in the scene; the node gets it in its own coordinates
            final var point = this.worldView.localToScene(x, y);
            this.worldView.fireEvent(new MouseEvent(type, point.getX(), point.getY(), 0, 0, button, 1,
                    false, false, false, false,
                    button == MouseButton.PRIMARY, false, button == MouseButton.SECONDARY, false, false, false, null));
        }

        void type(final KeyCode key) {
            for (final var type : List.of(KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED)) {
                this.scene.getFocusOwner().fireEvent(new KeyEvent(type, "", "", key, false, false, false, false));
            }
        }

        /// Returns a position in the scene, measured from the upper left corner of a cell.
        double[] positionOf(final Cell cell, final double offset) {
            final var viewport = this.viewModel.getViewport();
            final var point = this.worldView.localToScene(
                    this.worldView.snapPositionX(viewport.toScreenX(cell.x())) + offset,
                    this.worldView.snapPositionY(viewport.toScreenY(cell.y())) + offset);
            return new double[] {point.getX(), point.getY()};
        }

        int colorInCell(final WritableImage image, final Cell cell) {
            final var position = positionOf(cell, this.viewModel.getViewport().cellSize() / 2);
            return image.getPixelReader().getArgb((int) position[0], (int) position[1]);
        }

        private void fire(final EventType<MouseEvent> type, final MouseButton button, final Cell cell) {
            final var viewport = this.viewModel.getViewport();
            final var center = viewport.cellSize() / 2;
            fire(type, button, viewport.toScreenX(cell.x()) + center, viewport.toScreenY(cell.y()) + center);
        }
    }
}
