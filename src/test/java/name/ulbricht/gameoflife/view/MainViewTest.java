package name.ulbricht.gameoflife.view;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.event.EventType;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.SplitPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.TreeCell;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.gameoflife.GameOfLifeApp;
import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Worlds;
import name.ulbricht.gameoflife.settings.Appearance;
import name.ulbricht.gameoflife.settings.InMemoryPreferencesFactory;
import name.ulbricht.gameoflife.settings.Settings;
import name.ulbricht.gameoflife.settings.SettingsStore;
import name.ulbricht.gameoflife.settings.WindowState;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void leftButtonDrawsAfterALostReleaseOfTheRightButton() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            // a dialog has received the release
            window.press(MouseButton.SECONDARY, new Cell(5, 5));
            window.press(MouseButton.PRIMARY, new Cell(0, 0));
            window.drag(MouseButton.PRIMARY, new Cell(2, 0));
            window.release(MouseButton.PRIMARY, new Cell(2, 0));

            assertEquals(Worlds.BLINKER, window.generation());
            assertNull(window.worldView.getCursor());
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
    void worldGetsTheFocusAfterAClickInTheLibrary() throws Exception {
        final var window = onFxThread(Window::new);
        onFxThread(() -> {
            final var tree = window.library().getTree();
            tree.requestFocus();
            tree.fireEvent(new MouseEvent(MouseEvent.MOUSE_RELEASED, 0, 0, 0, 0, MouseButton.PRIMARY, 1,
                    false, false, false, false, false, false, false, false, false, false, null));
            return null;
        });

        assertEquals(window.worldView, onFxThread(window.scene::getFocusOwner));
    }

    @Test
    void textFieldsKeepTheirKeys() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.GLIDER);
            final var stage = new Stage();
            stage.setScene(window.scene);
            stage.show();
            try {
                for (final var field : List.of(window.library().getSearchField(), window.ruleField())) {
                    field.requestFocus();
                    for (final var key : List.of(KeyCode.SPACE, KeyCode.PERIOD, KeyCode.HOME, KeyCode.G, KeyCode.F)) {
                        window.type(key);
                    }
                }
                assertEquals(0, window.viewModel.getSnapshot().number());
                assertFalse(window.viewModel.isRunning());
                assertTrue(window.viewModel.gridVisibleProperty().get());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void clipboardKeysInTheRuleFieldDoNotReachTheMenu() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var stage = new Stage();
            stage.setScene(window.scene);
            stage.show();
            try {
                final var field = window.ruleField();
                final var content = new ClipboardContent();
                content.putString("B36/S23");
                Clipboard.getSystemClipboard().setContent(content);
                field.requestFocus();
                field.getEditor().selectAll();
                window.typeShortcut(KeyCode.V);
                assertEquals("B36/S23", field.getEditor().getText());
                assertEquals("", window.dialogs.getError());

                field.getEditor().selectAll();
                window.typeShortcut(KeyCode.C);
                assertEquals("B36/S23", Clipboard.getSystemClipboard().getString());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void libraryPatternFollowsThePointerUntilItIsPlaced() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.chooseFromLibrary("Blinker");
            assertEquals("Click to place the pattern, Esc to cancel", window.text("hintLabel"));
            window.move(new Cell(5, 5));
            assertEquals(Generation.EMPTY, window.generation());
            window.layout();
            final var preview = window.colorInCell(window.scene.snapshot(null), new Cell(5, 5));
            assertNotEquals(0xfffbfbfb, preview);
            assertNotEquals(0xff1f6fb5, preview);
            window.fire(MouseEvent.MOUSE_EXITED, MouseButton.NONE, -1, -1);
            assertEquals(Optional.empty(), window.viewModel.getPreview());

            window.press(MouseButton.PRIMARY, new Cell(5, 5));
            window.drag(MouseButton.PRIMARY, new Cell(9, 9));
            window.release(MouseButton.PRIMARY, new Cell(9, 9));
            assertEquals(Worlds.BLINKER.translate(4, 5), window.generation());
            assertEquals("", window.text("hintLabel"));

            window.chooseFromLibrary("Glider");
            window.worldView.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE, false, false,
                    false, false));
            assertNull(window.viewModel.placingProperty().get());
            return null;
        });
    }

    @Test
    void clickInTheLibraryChoosesThePattern() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var line = window.library().getTree().lookupAll(".tree-cell").stream().map(TreeCell.class::cast)
                    .filter(cell -> "Blinker".equals(cell.getText())).findFirst().orElseThrow();
            line.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 5, 5, 0, 0, MouseButton.PRIMARY, 1,
                    false, false, false, false, false, false, false, false, false, false, null));
            assertEquals("Blinker", window.viewModel.placingProperty().get().name());
            return null;
        });
    }

    @Test
    void spaceStartsTheSimulationRightAfterTheStart() throws Exception {
        InMemoryPreferencesFactory.reset();
        final var stage = onFxThread(() -> start(new GameOfLifeApp())).stage();
        onFxThread(() -> {
            final var scene = stage.getScene();
            try {
                scene.getFocusOwner().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.SPACE, false,
                        false, false, false));
                scene.getFocusOwner().fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.SPACE, false,
                        false, false, false));
                assertEquals("Stop", scene.lookup("#runButton").getAccessibleText());
                assertEquals(scene.lookup("#worldView"), scene.getFocusOwner());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void worldGetsTheFocusOfAHiddenLibrary() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            // a control is focused only in a window that is shown; here it is a headless one
            final var stage = new Stage();
            stage.setScene(window.scene);
            stage.show();
            try {
                window.library().getSearchField().requestFocus();
                assertTrue(window.library().isFocusWithin());
                window.<CheckMenuItem>control("libraryMenuItem").setSelected(false);
                assertEquals(window.worldView, window.scene.getFocusOwner());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void shortcutsReachTheFileCommands(@TempDir final Path folder) throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var stage = new Stage();
            stage.setScene(window.scene);
            stage.show();
            try {
                window.worldView.requestFocus();
                window.viewModel.edit(Worlds.BLINKER);
                window.dialogs.setFile(folder.resolve("first.rle"));
                window.typeShortcut(KeyCode.S);
                assertTrue(Files.exists(folder.resolve("first.rle")));
                window.dialogs.setFile(folder.resolve("second.rle"));
                window.typeShortcut(KeyCode.S, true);
                assertTrue(Files.exists(folder.resolve("second.rle")));
                window.typeShortcut(KeyCode.N);
                assertEquals(Generation.EMPTY, window.generation());
                window.typeShortcut(KeyCode.O);
                assertEquals(3, window.generation().population());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void searchShowsOnlyMatchingPatterns() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.library().getSearchField().setText("GUN");
            final var categories = window.library().getTree().getRoot().getChildren();
            assertEquals(1, categories.size());
            assertEquals(2, categories.getFirst().getChildren().size());
            window.library().getSearchField().setText("");
            assertEquals(5, categories.size());
            return null;
        });
    }

    @Test
    void libraryCanBeHidden() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var splitPane = window.<SplitPane>control("splitPane");
            final var button = window.<ToggleButton>control("libraryButton");
            final var width = window.worldView.getWidth();
            button.fire();
            window.layout();
            assertEquals(1, splitPane.getItems().size());
            assertTrue(window.worldView.getWidth() > width);
            assertFalse(window.<CheckMenuItem>control("libraryMenuItem").isSelected());
            button.fire();
            window.layout();
            assertEquals(width, window.worldView.getWidth(), 2);
            return null;
        });
    }

    @Test
    void ruleFieldChangesTheRuleAndIgnoresInvalidInput() throws Exception {
        final var window = onFxThread(Window::new);
        onFxThread(() -> {
            final var field = window.ruleField();
            assertEquals("Conway (B3/S23)", field.getEditor().getText());
            field.getEditor().setText("B0/S");
            assertTrue(field.getPseudoClassStates().contains(PseudoClass.getPseudoClass("invalid")));
            field.commitValue();
            return null;
        });
        onFxThread(() -> {
            final var field = window.ruleField();
            assertEquals(Rule.CONWAY, window.viewModel.ruleProperty().get());
            assertEquals("Conway (B3/S23)", field.getEditor().getText());
            field.getEditor().setText("b36/s23");
            field.commitValue();
            assertEquals(Rule.parse("B36/S23"), window.viewModel.ruleProperty().get());
            assertEquals("HighLife (B36/S23)", field.getEditor().getText());
            return null;
        });
    }

    @Test
    void worldGetsTheFocusAfterARuleWasChosenFromTheList() throws Exception {
        final var window = onFxThread(Window::new);
        final var stage = onFxThread(() -> {
            final var shown = new Stage();
            shown.setScene(window.scene);
            shown.show();
            window.ruleField().requestFocus();
            window.ruleField().show();
            window.ruleField().getSelectionModel().select(1);
            window.ruleField().hide();
            return shown;
        });
        onFxThread(() -> {
            assertEquals(Rule.parse("B36/S23"), window.viewModel.ruleProperty().get());
            assertEquals(window.worldView, window.scene.getFocusOwner());
            stage.close();
            return null;
        });
    }

    @Test
    void ruleInUseCanBeChosenWithTheEnterKey() throws Exception {
        final var window = onFxThread(Window::new);
        assertRuleInUseCanBeChosen(window, () -> {
            window.ruleField().getEditor().setText("b3/s23");
            window.type(KeyCode.ENTER);
            assertEquals("Conway (B3/S23)", window.ruleField().getEditor().getText());
        });
    }

    @Test
    void ruleInUseCanBeChosenByLeavingTheField() throws Exception {
        final var window = onFxThread(Window::new);
        assertRuleInUseCanBeChosen(window, () -> {
            window.ruleField().getEditor().setText("b3/s23");
            window.worldView.requestFocus();
            assertEquals("Conway (B3/S23)", window.ruleField().getEditor().getText());
        });
    }

    @Test
    void passingTheRuleFieldIsNoChoice() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.changeRule(Rule.parse("B36/S23"));
            window.viewModel.showInitialPattern();
            window.ruleField().requestFocus();
            window.worldView.requestFocus();
            window.viewModel.clear();
            assertEquals(Rule.parse("B36/S23"), window.viewModel.ruleProperty().get());
            return null;
        });
    }

    @Test
    void ruleInUseCanBeChosenWithAClickInTheList() throws Exception {
        final var window = onFxThread(Window::new);
        assertRuleInUseCanBeChosen(window, () -> {
            window.ruleField().show();
            final var list = ((ComboBoxListViewSkin<?>) window.ruleField().getSkin()).getPopupContent();
            list.applyCss();
            ((ListView<?>) list).layout();
            final var line = list.lookupAll(".list-cell").stream().map(ListCell.class::cast)
                    .filter(cell -> "Conway (B3/S23)".equals(cell.getText())).findFirst().orElseThrow();
            line.fireEvent(new MouseEvent(MouseEvent.MOUSE_RELEASED, 5, 5, 0, 0, MouseButton.PRIMARY, 1,
                    false, false, false, false, false, false, false, false, false, false, null));
            assertFalse(window.ruleField().isShowing());
        });
    }

    @Test
    void ruleInUseCanBeChosenWithTheEnterKeyInTheList() throws Exception {
        final var window = onFxThread(Window::new);
        assertRuleInUseCanBeChosen(window, () -> {
            window.ruleField().show();
            window.type(KeyCode.ENTER);
            assertFalse(window.ruleField().isShowing());
        });
    }

    /// The initial pattern has brought Conway's rule, but the user has chosen another one before.
    private static void assertRuleInUseCanBeChosen(final Window window, final Runnable choice) throws Exception {
        onFxThread(() -> {
            final var stage = new Stage();
            stage.setScene(window.scene);
            stage.show();
            try {
                window.viewModel.changeRule(Rule.parse("B36/S23"));
                window.viewModel.showInitialPattern();
                window.viewModel.step();
                window.ruleField().requestFocus();
                choice.run();
                assertEquals(1, window.viewModel.getSnapshot().number());
                window.viewModel.clear();
                assertEquals(Rule.CONWAY, window.viewModel.ruleProperty().get());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void statisticsStayReadableInTheSmallestWindow() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.changeRule(Rule.parse("B36/S23"));
            window.viewModel.edit(Worlds.GLIDER.translate(99_999, 0).with(Worlds.GLIDER.cells()));
            window.chooseFromLibrary("Glider");
            window.scene.getRoot().resize(840, 400);
            window.layout();
            for (final var id : List.of("generationLabel", "populationLabel", "extentLabel", "zoomLabel")) {
                final var label = window.<Label>control(id);
                assertTrue(label.getWidth() >= label.prefWidth(-1), id);
            }
            return null;
        });
    }

    @Test
    void runningSimulationMovesOnByItself() throws Exception {
        final var moved = new CompletableFuture<Void>();
        final var window = onFxThread(Window::new);
        onFxThread(() -> {
            window.viewModel.edit(Worlds.GLIDER);
            window.viewModel.snapshotProperty().subscribe(snapshot -> {
                if (snapshot.number() > 0) {
                    moved.complete(null);
                }
            });
            window.<Button>control("runButton").fire();
            return null;
        });
        moved.get(30, TimeUnit.SECONDS);
        onFxThread(() -> {
            window.<Button>control("runButton").fire();
            return null;
        });
    }

    @Test
    void savesAndOpensFiles(@TempDir final Path folder) throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.changeRule(Rule.parse("B36/S23"));
            window.press(MouseButton.PRIMARY, new Cell(0, 0));
            window.drag(MouseButton.PRIMARY, new Cell(2, 0));
            window.release(MouseButton.PRIMARY, new Cell(2, 0));
            assertEquals("*Game of Life", window.title());

            window.dialogs.setFile(folder.resolve("test"));
            window.<Button>control("saveButton").fire();
            final var file = folder.resolve("test.rle");
            assertEquals("x = 3, y = 1, rule = B36/S23\n3o!\n", Files.readString(file));
            assertEquals("test.rle – Game of Life", window.title());

            final var other = new Window();
            other.dialogs.setFile(file);
            other.<Button>control("openButton").fire();
            assertEquals(3, other.generation().population());
            assertEquals(Rule.parse("B36/S23"), other.ruleField().getValue());
            assertEquals("test.rle – Game of Life", other.title());
            return null;
        });
    }

    @Test
    void failedOpenShowsTheReasonAndKeepsTheWorld(@TempDir final Path folder) throws Exception {
        final var damaged = Files.writeString(folder.resolve("damaged.rle"), "x = 1, y = 1\n?!");
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.GLIDER);
            window.dialogs.setFile(damaged);
            window.<Button>control("openButton").fire();
            assertTrue(window.dialogs.getError().contains("damaged.rle"));
            assertTrue(window.dialogs.getError().contains("Line 2"));

            window.dialogs.setFile(folder.resolve("missing.rle"));
            window.<Button>control("openButton").fire();
            assertTrue(window.dialogs.getError().contains("missing.rle"));
            assertEquals(Worlds.GLIDER, window.generation());
            return null;
        });
    }

    @Test
    void asksBeforeUnsavedChangesAreLost(@TempDir final Path folder) throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var newButton = window.<Button>control("newButton");
            window.viewModel.edit(Worlds.GLIDER);
            assertTrue(window.viewModel.confirmUnsavedChanges());
            window.press(MouseButton.PRIMARY, new Cell(20, 20));
            window.release(MouseButton.PRIMARY, new Cell(20, 20));

            window.dialogs.setChoice(Dialogs.UnsavedChoice.CANCEL);
            newButton.fire();
            assertEquals(6, window.generation().population());

            // saving is canceled in the file dialog
            window.dialogs.setChoice(Dialogs.UnsavedChoice.SAVE);
            newButton.fire();
            assertEquals(6, window.generation().population());

            window.dialogs.setFile(folder.resolve("saved.rle"));
            newButton.fire();
            assertEquals(Generation.EMPTY, window.generation());
            assertTrue(Files.exists(folder.resolve("saved.rle")));

            window.press(MouseButton.PRIMARY, new Cell(0, 0));
            window.release(MouseButton.PRIMARY, new Cell(0, 0));
            window.dialogs.setChoice(Dialogs.UnsavedChoice.DISCARD);
            newButton.fire();
            assertEquals(Generation.EMPTY, window.generation());
            return null;
        });
    }

    @Test
    void exitAsksAboutUnsavedChanges() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.press(MouseButton.PRIMARY, new Cell(0, 0));
            window.release(MouseButton.PRIMARY, new Cell(0, 0));
            window.dialogs.setChoice(Dialogs.UnsavedChoice.CANCEL);
            window.fireMenuItem("Exit");
            assertTrue(window.dialogs.wasAsked());
            return null;
        });
    }

    @Test
    void closingTheWindowAsksAboutUnsavedChanges() throws Exception {
        InMemoryPreferencesFactory.reset();
        final var stage = onFxThread(() -> start(new GameOfLifeApp())).stage();
        onFxThread(() -> {
            final var worldView = stage.getScene().lookup("#worldView");
            final var point = worldView.localToScene(20, 20);
            for (final var type : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED)) {
                worldView.fireEvent(new MouseEvent(type, point.getX(), point.getY(), 0, 0, MouseButton.PRIMARY, 1,
                        false, false, false, false, true, false, false, false, false, false, null));
            }
            requestClose(stage, ButtonData.CANCEL_CLOSE);
            assertTrue(stage.isShowing());
            requestClose(stage, ButtonData.NO);
            assertFalse(stage.isShowing());
            return null;
        });
    }

    @Test
    void dialogsReturnTheAnswer() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var stage = new Stage();
            stage.setScene(window.scene);
            stage.show();
            try {
                final var dialogs = new WindowDialogs(window.worldView);
                answerNextDialog(ButtonData.YES);
                assertEquals(Dialogs.UnsavedChoice.SAVE, dialogs.askAboutUnsavedChanges());
                answerNextDialog(ButtonData.NO);
                assertEquals(Dialogs.UnsavedChoice.DISCARD, dialogs.askAboutUnsavedChanges());
                answerNextDialog(ButtonData.CANCEL_CLOSE);
                assertEquals(Dialogs.UnsavedChoice.CANCEL, dialogs.askAboutUnsavedChanges());

                answerNextDialog(ButtonData.YES);
                assertTrue(dialogs.confirmOverwrite(Path.of("test.rle")));
                answerNextDialog(ButtonData.CANCEL_CLOSE);
                assertFalse(dialogs.confirmOverwrite(Path.of("test.rle")));

                answerNextDialog(ButtonData.OK_DONE);
                assertEquals(OptionalInt.of(40), dialogs.askForDensity(40));
                answerNextDialog(ButtonData.CANCEL_CLOSE);
                assertEquals(OptionalInt.empty(), dialogs.askForDensity(40));

                answerNextDialog(ButtonData.OK_DONE);
                dialogs.showError("Error");

                answerNextDialog(ButtonData.CANCEL_CLOSE);
                dialogs.showAbout(AboutInfo.ofRuntime());
            } finally {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void densityPaneShowsTheValueOfItsSlider() throws Exception {
        onFxThread(() -> {
            final var pane = new DensityPane(40);
            final var slider = (Slider) pane.getContent().lookup("#slider");
            final var label = (Label) pane.getContent().lookup("#valueLabel");
            assertEquals("40 %", label.getText());

            slider.setValue(62.7);
            assertEquals("62 %", label.getText());
            assertEquals(62, pane.getPercent());
            slider.setValue(100);
            assertEquals(95, pane.getPercent());
            return null;
        });
    }

    @Test
    void aboutPaneShowsTheValues() throws Exception {
        onFxThread(() -> {
            final var pane = new AboutPane(new AboutInfo("Version 1.2.3", "27+36", "27.0.1", "Linux 6.8 (amd64)"));
            final var content = pane.getContent();
            assertEquals("Version 1.2.3", ((Label) content.lookup("#versionLabel")).getText());
            assertEquals("27+36", ((Label) content.lookup("#javaLabel")).getText());
            assertEquals("27.0.1", ((Label) content.lookup("#javaFxLabel")).getText());
            assertEquals("Linux 6.8 (amd64)", ((Label) content.lookup("#operatingSystemLabel")).getText());
            assertEquals(List.of(ButtonData.CANCEL_CLOSE),
                    pane.getButtonTypes().stream().map(ButtonType::getButtonData).toList());
            return null;
        });
    }

    @Test
    void helpMenuShowsTheAboutDialog() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.fireMenuItem("About Game of Life…");
            assertEquals(AboutInfo.ofRuntime(), window.dialogs.getAbout());
            return null;
        });
    }

    /// Closes a window like the user and answers the question that appears.
    private static void requestClose(final Stage stage, final ButtonData answer) {
        answerNextDialog(answer);
        stage.fireEvent(new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST));
    }

    /// Presses a button of the dialog that is shown next. Showing it blocks until then.
    private static void answerNextDialog(final ButtonData answer) {
        Platform.runLater(() -> {
            final var dialog = javafx.stage.Window.getWindows().stream().map(window -> window.getScene().getRoot())
                    .filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElseThrow();
            final var type = dialog.getButtonTypes().stream()
                    .filter(button -> button.getButtonData() == answer).findFirst().orElseThrow();
            ((Button) dialog.lookupButton(type)).fire();
        });
    }

    @Test
    void copiedWorldCanBePasted() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.GLIDER);
            window.fireMenuItem("Copy world");
            window.fireMenuItem("Paste pattern");
            assertEquals(Worlds.GLIDER, window.viewModel.placingProperty().get().cells());

            window.viewModel.cancelPlacing();
            final var content = new ClipboardContent();
            content.putString("no pattern");
            Clipboard.getSystemClipboard().setContent(content);
            window.fireMenuItem("Paste pattern");
            assertTrue(window.dialogs.getError().contains("Line 1"));
            assertNull(window.viewModel.placingProperty().get());
            return null;
        });
    }

    @Test
    void randomFillUsesTheChosenDensity() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.fireMenuItem("Random fill…");
            assertEquals(Generation.EMPTY, window.generation());
            window.dialogs.setDensity(OptionalInt.of(50));
            window.fireMenuItem("Random fill…");
            final var visible = window.viewModel.getViewport().visibleCells();
            assertEquals(0.5, (double) window.generation().population() / visible.width() / visible.height(), 0.05);
            window.fireMenuItem("Random fill…");
            assertEquals(50, window.dialogs.getOfferedDensity());
            return null;
        });
    }

    @Test
    void startsWithTheGosperGliderGun() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.showInitialPattern();
            assertEquals(36, window.generation().population());
            assertFalse(window.viewModel.isRunning());
            assertEquals("Game of Life", window.title());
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

    @Test
    void historyShowsThePopulationAndCanBeHidden() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            final var history = window.<HistoryView>control("historyView");
            window.viewModel.edit(Worlds.R_PENTOMINO);
            window.layout();
            final var before = history.snapshot(null, null);
            for (var step = 0; step < 150; step++) {
                window.viewModel.step();
            }
            window.layout();
            final var after = history.snapshot(null, null);
            assertTrue(countPixels(after, 0xff1f6fb5) > countPixels(before, 0xff1f6fb5) + 100);

            final var height = window.worldView.getHeight();
            window.<ToggleButton>control("historyButton").fire();
            window.layout();
            assertTrue(window.worldView.getHeight() > height);
            window.<CheckMenuItem>control("historyMenuItem").setSelected(true);
            window.layout();
            assertEquals(height, window.worldView.getHeight(), 2);
            return null;
        });
    }

    @Test
    void colorSchemeChangesTheColors() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.edit(Worlds.of("O"));
            window.<RadioMenuItem>control("darkMenuItem").fire();
            window.layout();
            assertEquals(Appearance.DARK, window.viewModel.appearanceProperty().get());
            assertEquals(0xff6fc3ff, window.colorInCell(window.scene.snapshot(null), new Cell(0, 0)));

            window.<RadioMenuItem>control("lightMenuItem").fire();
            window.layout();
            assertEquals(0xff1f6fb5, window.colorInCell(window.scene.snapshot(null), new Cell(0, 0)));
            return null;
        });
    }

    @Test
    void patternsDoNotChangeThePreferredRule() throws Exception {
        onFxThread(() -> {
            final var window = new Window();
            window.viewModel.changeRule(Rule.parse("B36/S23"));
            window.viewModel.showInitialPattern();
            assertEquals(Rule.CONWAY, window.ruleField().getValue());

            window.<Button>control("newButton").fire();
            assertEquals(Rule.parse("B36/S23"), window.ruleField().getValue());
            return null;
        });
    }

    @Test
    void applicationRemembersWindowAndSettings() throws Exception {
        InMemoryPreferencesFactory.reset();
        final var first = onFxThread(() -> start(new GameOfLifeApp()));
        onFxThread(() -> {
            assertEquals("Game of Life", first.stage().getTitle());
            assertEquals(List.of(16.0, 20.0, 24.0, 32.0, 40.0, 48.0, 64.0, 128.0, 256.0),
                    first.stage().getIcons().stream().map(Image::getWidth).toList());
            first.stage().setX(40);
            first.stage().setY(30);
            first.stage().setWidth(900);
            first.stage().setHeight(600);
            final var scene = first.stage().getScene();
            ((SplitPane) scene.lookup("#splitPane")).setDividerPositions(0.4);
            ((ToggleButton) scene.lookup("#libraryButton")).fire();
            ((Slider) scene.lookup("#speedSlider")).setValue(25);
            ((ComboBox<?>) scene.lookup("#ruleField")).getSelectionModel().select(1);
            ((CheckMenuItem) menuItem(scene, "gridMenuItem")).setSelected(false);
            menuItem(scene, "darkMenuItem").fire();
            return null;
        });
        onFxThread(() -> {
            first.stage().close();
            first.app().stop();
            return null;
        });

        final var settings = new SettingsStore().load();
        assertEquals(new WindowState(40, 30, 900, 600, false), settings.window().orElseThrow());
        assertFalse(settings.library().visible());
        assertEquals(0.4, settings.library().divider(), 0.01);
        assertTrue(settings.history().visible());
        assertEquals(25, settings.speed());
        assertEquals(Rule.parse("B36/S23"), settings.rule());
        assertFalse(settings.gridVisible());
        assertEquals(Appearance.DARK, settings.appearance());

        // the divider is rounded to whole pixels, but must not wander from start to start
        for (var start = 0; start < 5; start++) {
            final var next = onFxThread(() -> start(new GameOfLifeApp()));
            onFxThread(() -> {
                assertFalse(((ToggleButton) next.stage().getScene().lookup("#libraryButton")).isSelected());
                next.stage().close();
                next.app().stop();
                return null;
            });
        }
        final var later = new SettingsStore().load();
        assertEquals(settings.window(), later.window());
        assertEquals(settings.library(), later.library());
        assertEquals(settings.history().divider(), later.history().divider(), 1.0 / 500);
        assertEquals(settings.speed(), later.speed());
        assertEquals(settings.rule(), later.rule());
        assertEquals(settings.gridVisible(), later.gridVisible());
        assertEquals(settings.appearance(), later.appearance());
    }

    private static MenuItem menuItem(final Scene scene, final String id) {
        return ((MenuBar) scene.lookup(".menu-bar")).getMenus().stream().flatMap(MainViewTest::itemsOf)
                .filter(item -> id.equals(item.getId())).findFirst().orElseThrow();
    }

    private static Stream<MenuItem> itemsOf(final Menu menu) {
        return menu.getItems().stream()
                .flatMap(item -> item instanceof final Menu submenu ? itemsOf(submenu) : Stream.of(item));
    }

    @Test
    void unreachableWindowIsNotRestored() throws Exception {
        final var stage = startWith(new WindowState(90_000, 90_000, 900, 600, false)).stage();
        onFxThread(() -> {
            assertTrue(stage.getX() < 90_000);
            assertTrue(stage.getY() < 90_000);
            stage.close();
            return null;
        });
    }

    @Test
    void maximizedWindowIsRestoredAndKeepsItsNormalSize() throws Exception {
        final var state = new WindowState(40, 30, 900, 600, true);
        final var started = startWith(state);
        onFxThread(() -> {
            assertTrue(started.stage().isMaximized());
            started.app().stop();
            started.stage().close();
            return null;
        });

        assertEquals(Optional.of(state), new SettingsStore().load().window());
    }

    private static StartedApp startWith(final WindowState window) throws Exception {
        InMemoryPreferencesFactory.reset();
        final var defaults = Settings.DEFAULTS;
        new SettingsStore().save(new Settings(Optional.of(window), defaults.library(), defaults.history(),
                defaults.appearance(), defaults.gridVisible(), defaults.speed(), defaults.rule(), defaults.folder()));
        return onFxThread(() -> start(new GameOfLifeApp()));
    }

    private record StartedApp(GameOfLifeApp app, Stage stage) {
    }

    private static StartedApp start(final GameOfLifeApp app) throws Exception {
        final var stage = new Stage();
        app.start(stage);
        return new StartedApp(app, stage);
    }

    private static long countPixels(final WritableImage image, final int color) {
        final var reader = image.getPixelReader();
        return IntStream.range(0, (int) (image.getWidth() * image.getHeight()))
                .filter(i -> reader.getArgb(i % (int) image.getWidth(), i / (int) image.getWidth()) == color).count();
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
        final var image = onFxThread(() -> {
            final var scene = new Scene(new AboutPane(AboutInfo.ofRuntime()));
            scene.getStylesheets().add(MainView.getStylesheet());
            return scene.snapshot(null);
        });
        write(image, Path.of(System.getProperty("screenshot.about")));
    }

    private static WritableImage renderWindow(final Appearance appearance, final String pattern) throws Exception {
        return onFxThread(() -> {
            final var window = new Window();
            window.viewModel.appearanceProperty().set(appearance);
            window.viewModel.showInitialPattern();
            for (var step = 0; step < 150; step++) {
                window.viewModel.step();
            }
            window.viewModel.fitView();
            window.chooseFromLibrary(pattern);
            window.move(window.viewModel.getViewport().toCell(200, 400));
            window.layout();
            return window.scene.snapshot(null);
        });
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

    /// The content of the main window in a scene that is never shown.
    private static final class Window {

        private final MainViewModel viewModel;
        private final Scene scene;
        private final WorldView worldView;
        private final FXMLLoader loader;
        private final FixedDialogs dialogs = new FixedDialogs();

        Window() throws Exception {
            this.loader = MainView.load();
            final Parent root = this.loader.getRoot();
            this.scene = new Scene(root, WIDTH, HEIGHT);
            this.viewModel = control("viewModel");
            this.viewModel.connect(this.dialogs, TextClipboard.ofSystem());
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

        LibraryView library() {
            return control("libraryView");
        }

        ComboBox<Rule> ruleField() {
            return control("ruleField");
        }

        String title() {
            return this.viewModel.titleProperty().get();
        }

        void chooseFromLibrary(final String name) {
            final var tree = library().getTree();
            for (final var category : tree.getRoot().getChildren()) {
                for (final var item : category.getChildren()) {
                    if (item.getValue().text().equals(name)) {
                        tree.getSelectionModel().select(item);
                        tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false,
                                false));
                        return;
                    }
                }
            }
            throw new AssertionError("No pattern " + name);
        }

        void fireMenuItem(final String text) {
            final var menuBar = (MenuBar) this.scene.getRoot().lookup(".menu-bar");
            menuBar.getMenus().stream().flatMap(menu -> menu.getItems().stream())
                    .filter(item -> item.getText() != null && item.getText().replace("_", "").equals(text))
                    .findFirst().orElseThrow().fire();
        }

        void move(final Cell cell) {
            fire(MouseEvent.MOUSE_MOVED, MouseButton.NONE, cell);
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

        void typeShortcut(final KeyCode code) {
            typeShortcut(code, false);
        }

        void typeShortcut(final KeyCode code, final boolean shift) {
            this.scene.getFocusOwner().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, true, false,
                    false));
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
