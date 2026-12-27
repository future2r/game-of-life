package name.ulbricht.gameoflife;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import javafx.scene.Node;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.SplitPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.settings.Appearance;
import name.ulbricht.gameoflife.settings.InMemoryPreferencesFactory;
import name.ulbricht.gameoflife.settings.Settings;
import name.ulbricht.gameoflife.settings.SettingsStore;
import name.ulbricht.gameoflife.settings.WindowState;
import name.ulbricht.gameoflife.view.FxToolkit;
import name.ulbricht.gameoflife.view.InputEvents;

import static name.ulbricht.gameoflife.view.DialogRobot.answerNextDialog;
import static name.ulbricht.gameoflife.view.FxToolkit.callOnFxThread;
import static name.ulbricht.gameoflife.view.FxToolkit.runOnFxThread;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Starts and closes the whole application.
@ExtendWith(FxToolkit.class)
class GameOfLifeAppTest {

    private static final Rule HIGH_LIFE = Rule.parse("B36/S23");

    @Test
    void spaceStartsTheSimulationRightAfterTheStart() throws Exception {
        final var stage = startForTheFirstTime().stage();
        runOnFxThread(() -> {
            final var scene = stage.getScene();
            try {
                scene.getFocusOwner().fireEvent(InputEvents.key(KeyEvent.KEY_PRESSED, KeyCode.SPACE));
                scene.getFocusOwner().fireEvent(InputEvents.key(KeyEvent.KEY_RELEASED, KeyCode.SPACE));
                assertEquals("Stop", scene.lookup("#runButton").getAccessibleText());
                assertEquals(scene.lookup("#worldView"), scene.getFocusOwner());
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void closingTheWindowAsksAboutUnsavedChanges() throws Exception {
        final var stage = startForTheFirstTime().stage();
        runOnFxThread(() -> {
            final var worldView = stage.getScene().lookup("#worldView");
            final var point = worldView.localToScene(20, 20);
            for (final var type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED)) {
                worldView.fireEvent(InputEvents.mouse(type, MouseButton.PRIMARY, point.getX(), point.getY()));
            }
            requestClose(stage, ButtonData.CANCEL_CLOSE);
            assertTrue(stage.isShowing());
            requestClose(stage, ButtonData.NO);
            assertFalse(stage.isShowing());
        });
    }

    @Test
    void windowHasTheTitleAndTheIconsOfTheApplication() throws Exception {
        final var stage = startForTheFirstTime().stage();
        runOnFxThread(() -> {
            assertEquals("Game of Life", stage.getTitle());
            assertEquals(List.of(16.0, 20.0, 24.0, 32.0, 40.0, 48.0, 64.0, 128.0, 256.0),
                    stage.getIcons().stream().map(Image::getWidth).toList());
            stage.close();
        });
    }

    @Test
    void applicationRemembersWindowAndSettings() throws Exception {
        final var settings = changeAndStoreAllSettings();

        assertEquals(new WindowState(40, 30, 900, 600, false), settings.window().orElseThrow());
        assertFalse(settings.library().visible());
        assertEquals(0.4, settings.library().divider(), 0.01);
        assertTrue(settings.history().visible());
        assertEquals(25, settings.speed());
        assertEquals(HIGH_LIFE, settings.rule());
        assertFalse(settings.gridVisible());
        assertEquals(Appearance.DARK, settings.appearance());
    }

    @Test
    void settingsStayTheSameFromStartToStart() throws Exception {
        final var settings = changeAndStoreAllSettings();
        for (var count = 0; count < 5; count++) {
            final var next = start();
            runOnFxThread(() -> {
                assertFalse(next.<ToggleButton>control("libraryButton").isSelected());
                next.quit();
            });
        }

        final var later = new SettingsStore().load();
        assertEquals(settings.window(), later.window());
        assertEquals(settings.library(), later.library());
        // the divider is rounded to whole pixels, but must not wander
        assertEquals(settings.history().divider(), later.history().divider(), 1.0 / 500);
        assertEquals(settings.speed(), later.speed());
        assertEquals(settings.rule(), later.rule());
        assertEquals(settings.gridVisible(), later.gridVisible());
        assertEquals(settings.appearance(), later.appearance());
    }

    @Test
    void unreachableWindowIsNotRestored() throws Exception {
        final var stage = startWith(new WindowState(90_000, 90_000, 900, 600, false)).stage();
        runOnFxThread(() -> {
            assertTrue(stage.getX() < 90_000);
            assertTrue(stage.getY() < 90_000);
            stage.close();
        });
    }

    @Test
    void maximizedWindowIsRestoredAndKeepsItsNormalSize() throws Exception {
        final var state = new WindowState(40, 30, 900, 600, true);
        final var started = startWith(state);
        runOnFxThread(() -> {
            assertTrue(started.stage().isMaximized());
            started.app().stop();
            started.stage().close();
        });

        assertEquals(Optional.of(state), new SettingsStore().load().window());
    }

    /// Starts the application, changes everything it remembers, and quits it.
    private static Settings changeAndStoreAllSettings() throws Exception {
        final var started = startForTheFirstTime();
        runOnFxThread(() -> {
            final var stage = started.stage();
            stage.setX(40);
            stage.setY(30);
            stage.setWidth(900);
            stage.setHeight(600);
            started.<SplitPane>control("splitPane").setDividerPositions(0.4);
            started.<ToggleButton>control("libraryButton").fire();
            started.<Slider>control("speedSlider").setValue(25);
            started.<ComboBox<?>>control("ruleField").getSelectionModel().select(1);
            ((CheckMenuItem) started.menuItem("gridMenuItem")).setSelected(false);
            started.menuItem("darkMenuItem").fire();
        });
        // the application records the window later on the JavaFX thread
        runOnFxThread(started::quit);
        return new SettingsStore().load();
    }

    /// Closes a window like the user and answers the question that appears.
    private static void requestClose(final Stage stage, final ButtonData answer) {
        answerNextDialog(answer);
        stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
    }

    private static StartedApp startWith(final WindowState window) throws Exception {
        InMemoryPreferencesFactory.reset();
        final var defaults = Settings.DEFAULTS;
        new SettingsStore().save(new Settings(Optional.of(window), defaults.library(), defaults.history(),
                defaults.appearance(), defaults.gridVisible(), defaults.speed(), defaults.rule(), defaults.folder()));
        return start();
    }

    private static StartedApp startForTheFirstTime() throws Exception {
        InMemoryPreferencesFactory.reset();
        return start();
    }

    private static StartedApp start() throws Exception {
        return callOnFxThread(() -> {
            final var app = new GameOfLifeApp();
            final var stage = new Stage();
            app.start(stage);
            return new StartedApp(app, stage);
        });
    }

    private record StartedApp(GameOfLifeApp app, Stage stage) {

        void quit() {
            this.stage.close();
            this.app.stop();
        }

        @SuppressWarnings("unchecked")
        <T extends Node> T control(final String id) {
            return (T) this.stage.getScene().lookup("#" + id);
        }

        MenuItem menuItem(final String id) {
            final var menuBar = (MenuBar) this.stage.getScene().lookup(".menu-bar");
            return menuBar.getMenus().stream().flatMap(StartedApp::itemsOf)
                    .filter(item -> id.equals(item.getId())).findFirst().orElseThrow();
        }

        private static Stream<MenuItem> itemsOf(final Menu menu) {
            return menu.getItems().stream()
                    .flatMap(item -> item instanceof final Menu submenu ? itemsOf(submenu) : Stream.of(item));
        }
    }
}
