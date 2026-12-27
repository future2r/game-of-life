package name.ulbricht.gameoflife.view;

import java.util.Optional;

import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.TreeCell;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Chooses patterns from the library of the main window.
@ExtendWith(FxToolkit.class)
class LibraryViewTest {

    @Test
    void libraryPatternFollowsThePointerUntilItIsPlaced() throws Exception {
        withWindow(window -> {
            window.chooseFromLibrary("Blinker");
            assertEquals("Click to place the pattern, Esc to cancel", window.text("hintLabel"));
            window.move(new Cell(5, 5));
            assertEquals(Generation.EMPTY, window.generation());
            window.layout();
            final var preview = window.colorInCell(new Cell(5, 5));
            assertNotEquals(TestWindow.LIGHT_BACKGROUND_COLOR, preview);
            assertNotEquals(TestWindow.LIGHT_CELL_COLOR, preview);
            window.fire(MouseEvent.MOUSE_EXITED, MouseButton.NONE, -1, -1);
            assertEquals(Optional.empty(), window.viewModel().getPreview());

            window.draw(new Cell(5, 5), new Cell(9, 9));
            assertEquals(Worlds.BLINKER.translate(4, 5), window.generation());
            assertEquals("", window.text("hintLabel"));

            window.chooseFromLibrary("Glider");
            window.worldView().fireEvent(InputEvents.key(KeyEvent.KEY_PRESSED, KeyCode.ESCAPE));
            assertNull(window.viewModel().placingProperty().get());
        });
    }

    @Test
    void clickInTheLibraryChoosesThePattern() throws Exception {
        withWindow(window -> {
            final var line = window.library().getTree().lookupAll(".tree-cell").stream().map(TreeCell.class::cast)
                    .filter(cell -> "Blinker".equals(cell.getText())).findFirst().orElseThrow();
            line.fireEvent(InputEvents.mouse(MouseEvent.MOUSE_CLICKED, MouseButton.PRIMARY, 5, 5));
            assertEquals("Blinker", window.viewModel().placingProperty().get().name());
        });
    }

    @Test
    void worldGetsTheFocusAfterAClickInTheLibrary() throws Exception {
        final var window = callOnFxThread(TestWindow::new);
        runOnFxThread(() -> {
            final var tree = window.library().getTree();
            tree.requestFocus();
            tree.fireEvent(InputEvents.mouse(MouseEvent.MOUSE_RELEASED, MouseButton.PRIMARY, 0, 0));
        });

        assertEquals(window.worldView(), callOnFxThread(window.scene()::getFocusOwner));
    }

    @Test
    void worldGetsTheFocusOfAHiddenLibrary() throws Exception {
        withShownWindow(window -> {
            window.library().getSearchField().requestFocus();
            assertTrue(window.library().isFocusWithin());
            window.<CheckMenuItem>control("libraryMenuItem").setSelected(false);
            assertEquals(window.worldView(), window.scene().getFocusOwner());
        });
    }

    @Test
    void searchShowsOnlyMatchingPatterns() throws Exception {
        withWindow(window -> {
            window.library().getSearchField().setText("GUN");
            final var categories = window.library().getTree().getRoot().getChildren();
            assertEquals(1, categories.size());
            assertEquals(2, categories.getFirst().getChildren().size());
            window.library().getSearchField().setText("");
            assertEquals(5, categories.size());
        });
    }

    @Test
    void libraryCanBeHidden() throws Exception {
        withWindow(window -> {
            final var splitPane = window.<SplitPane>control("splitPane");
            final var button = window.<ToggleButton>control("libraryButton");
            final var width = window.worldView().getWidth();
            button.fire();
            window.layout();
            assertEquals(1, splitPane.getItems().size());
            assertTrue(window.worldView().getWidth() > width);
            assertFalse(window.<CheckMenuItem>control("libraryMenuItem").isSelected());
            button.fire();
            window.layout();
            assertEquals(width, window.worldView().getWidth(), 2);
        });
    }
}
