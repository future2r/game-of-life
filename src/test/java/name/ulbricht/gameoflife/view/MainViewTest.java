package name.ulbricht.gameoflife.view;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import javafx.scene.Scene;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.WritableImage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Worlds;
import name.ulbricht.gameoflife.settings.Appearance;

import static name.ulbricht.gameoflife.view.FxToolkit.callOnFxThread;
import static name.ulbricht.gameoflife.view.TestWindow.withWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Looks at the main window as a whole.
@ExtendWith(FxToolkit.class)
class MainViewTest {

    private static final Rule HIGH_LIFE = Rule.parse("B36/S23");

    @Test
    void statisticsStayReadableInTheSmallestWindow() throws Exception {
        withWindow(window -> {
            window.viewModel().changeRule(HIGH_LIFE);
            window.viewModel().edit(Worlds.GLIDER.translate(99_999, 0).with(Worlds.GLIDER.cells()));
            window.chooseFromLibrary("Glider");
            window.scene().getRoot().resize(840, 400);
            window.layout();
            for (final var id : List.of("generationLabel", "populationLabel", "extentLabel", "zoomLabel")) {
                final var label = window.<Label>control(id);
                assertTrue(label.getWidth() >= label.prefWidth(-1), id);
            }
        });
    }

    @Test
    void historyShowsThePopulationAndCanBeHidden() throws Exception {
        withWindow(window -> {
            final var history = window.<HistoryView>control("historyView");
            window.viewModel().edit(Worlds.R_PENTOMINO);
            window.layout();
            final var linePixelsBefore = countPixels(history.snapshot(null, null), TestWindow.LIGHT_CELL_COLOR);
            step(window, 150);
            window.layout();
            final var linePixelsAfter = countPixels(history.snapshot(null, null), TestWindow.LIGHT_CELL_COLOR);
            assertTrue(linePixelsAfter > linePixelsBefore + 100);

            final var height = window.worldView().getHeight();
            window.<ToggleButton>control("historyButton").fire();
            window.layout();
            assertTrue(window.worldView().getHeight() > height);
            window.<CheckMenuItem>control("historyMenuItem").setSelected(true);
            window.layout();
            assertEquals(height, window.worldView().getHeight(), 2);
        });
    }

    @Test
    void colorSchemeChangesTheColors() throws Exception {
        withWindow(window -> {
            window.viewModel().edit(Worlds.of("O"));
            window.<RadioMenuItem>control("darkMenuItem").fire();
            window.layout();
            assertEquals(Appearance.DARK, window.viewModel().appearanceProperty().get());
            assertEquals(0xff6fc3ff, window.colorInCell(new Cell(0, 0)));

            window.<RadioMenuItem>control("lightMenuItem").fire();
            window.layout();
            assertEquals(TestWindow.LIGHT_CELL_COLOR, window.colorInCell(new Cell(0, 0)));
        });
    }

    /// Renders the light window in English, also for the picture in `README.md`:
    /// `mvnw test -Dtest=MainViewTest -Dscreenshot=docs/screenshot.png`.
    @Test
    @EnabledIfSystemProperty(named = "screenshot", matches = ".+")
    void renderScreenshot() throws Exception {
        write(renderWindow(Appearance.LIGHT, "Pulsar"), Path.of(System.getProperty("screenshot")));
    }

    /// Renders the dark window in German:
    /// `mvnw test -Dtest=MainViewTest -Dscreenshot.dark=target/screenshot-dark.png`.
    @Test
    @EnabledIfSystemProperty(named = "screenshot.dark", matches = ".+")
    void renderDarkScreenshot() throws Exception {
        Locale.setDefault(Locale.GERMANY);
        try {
            write(renderWindow(Appearance.DARK, "Kröte"), Path.of(System.getProperty("screenshot.dark")));
        } finally {
            Locale.setDefault(Locale.US);
        }
    }

    /// Renders the About dialog, light and in English:
    /// `mvnw test -Dtest=MainViewTest -Dscreenshot.about=target/about.png`.
    @Test
    @EnabledIfSystemProperty(named = "screenshot.about", matches = ".+")
    void renderAboutScreenshot() throws Exception {
        final var image = callOnFxThread(() -> {
            final var scene = new Scene(new AboutPane(AboutInfo.ofRuntime()));
            scene.getStylesheets().add(MainView.getStylesheet());
            return scene.snapshot(null);
        });
        write(image, Path.of(System.getProperty("screenshot.about")));
    }

    private static void step(final TestWindow window, final int steps) {
        for (var step = 0; step < steps; step++) {
            window.viewModel().step();
        }
    }

    private static long countPixels(final WritableImage image, final int color) {
        final var reader = image.getPixelReader();
        var count = 0L;
        for (var y = 0; y < (int) image.getHeight(); y++) {
            for (var x = 0; x < (int) image.getWidth(); x++) {
                if (reader.getArgb(x, y) == color) {
                    count++;
                }
            }
        }
        return count;
    }

    private static WritableImage renderWindow(final Appearance appearance, final String pattern) throws Exception {
        return callOnFxThread(() -> {
            final var window = new TestWindow();
            window.viewModel().appearanceProperty().set(appearance);
            window.viewModel().showInitialPattern();
            step(window, 150);
            window.viewModel().fitView();
            window.chooseFromLibrary(pattern);
            window.move(window.viewModel().getViewport().toCell(200, 400));
            window.layout();
            return window.snapshot();
        });
    }

    private static void write(final WritableImage image, final Path file) throws Exception {
        Files.createDirectories(file.toAbsolutePath().getParent());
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
}
