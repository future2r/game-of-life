package name.ulbricht.gameoflife.view;

import java.nio.file.Files;
import java.nio.file.Path;

import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Worlds;

import static name.ulbricht.gameoflife.view.TestWindow.withShownWindow;
import static name.ulbricht.gameoflife.view.TestWindow.withWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Opens and saves files from the main window.
@ExtendWith(FxToolkit.class)
class FileCommandsTest {

    private static final Rule HIGH_LIFE = Rule.parse("B36/S23");

    @Test
    void shortcutsReachTheFileCommands(@TempDir final Path folder) throws Exception {
        withShownWindow(window -> {
            window.worldView().requestFocus();
            window.viewModel().edit(Worlds.BLINKER);
            window.dialogs().setFile(folder.resolve("first.rle"));
            window.typeCtrl(KeyCode.S);
            assertTrue(Files.exists(folder.resolve("first.rle")));
            window.dialogs().setFile(folder.resolve("second.rle"));
            window.typeCtrlShift(KeyCode.S);
            assertTrue(Files.exists(folder.resolve("second.rle")));
            window.typeCtrl(KeyCode.N);
            assertEquals(Generation.EMPTY, window.generation());
            window.typeCtrl(KeyCode.O);
            assertEquals(3, window.generation().population());
        });
    }

    @Test
    void savesAndOpensFiles(@TempDir final Path folder) throws Exception {
        withWindow(window -> {
            window.viewModel().changeRule(HIGH_LIFE);
            window.draw(new Cell(0, 0), new Cell(2, 0));
            assertEquals("*Game of Life", window.title());

            window.dialogs().setFile(folder.resolve("test"));
            window.<Button>control("saveButton").fire();
            final var file = folder.resolve("test.rle");
            assertEquals("x = 3, y = 1, rule = B36/S23\n3o!\n", Files.readString(file));
            assertEquals("test.rle – Game of Life", window.title());

            final var other = new TestWindow();
            other.dialogs().setFile(file);
            other.<Button>control("openButton").fire();
            assertEquals(3, other.generation().population());
            assertEquals(HIGH_LIFE, other.ruleField().getValue());
            assertEquals("test.rle – Game of Life", other.title());
        });
    }

    @Test
    void failedOpenShowsTheReasonAndKeepsTheWorld(@TempDir final Path folder) throws Exception {
        final var damaged = Files.writeString(folder.resolve("damaged.rle"), "x = 1, y = 1\n?!");
        withWindow(window -> {
            window.viewModel().edit(Worlds.GLIDER);
            window.dialogs().setFile(damaged);
            window.<Button>control("openButton").fire();
            assertTrue(window.dialogs().getError().contains("damaged.rle"));
            assertTrue(window.dialogs().getError().contains("Line 2"));

            window.dialogs().setFile(folder.resolve("missing.rle"));
            window.<Button>control("openButton").fire();
            assertTrue(window.dialogs().getError().contains("missing.rle"));
            assertEquals(Worlds.GLIDER, window.generation());
        });
    }

    @Test
    void asksBeforeUnsavedChangesAreLost(@TempDir final Path folder) throws Exception {
        withWindow(window -> {
            final var newButton = window.<Button>control("newButton");
            window.viewModel().edit(Worlds.GLIDER);
            assertTrue(window.viewModel().confirmUnsavedChanges());
            window.click(new Cell(20, 20));

            window.dialogs().setChoice(Dialogs.UnsavedChoice.CANCEL);
            newButton.fire();
            assertEquals(6, window.generation().population());

            // saving is canceled in the file dialog
            window.dialogs().setChoice(Dialogs.UnsavedChoice.SAVE);
            newButton.fire();
            assertEquals(6, window.generation().population());

            window.dialogs().setFile(folder.resolve("saved.rle"));
            newButton.fire();
            assertEquals(Generation.EMPTY, window.generation());
            assertTrue(Files.exists(folder.resolve("saved.rle")));

            window.click(new Cell(0, 0));
            window.dialogs().setChoice(Dialogs.UnsavedChoice.DISCARD);
            newButton.fire();
            assertEquals(Generation.EMPTY, window.generation());
        });
    }

    @Test
    void exitAsksAboutUnsavedChanges() throws Exception {
        withWindow(window -> {
            window.click(new Cell(0, 0));
            window.dialogs().setChoice(Dialogs.UnsavedChoice.CANCEL);
            window.fireMenuItem("Exit");
            assertTrue(window.dialogs().wasAsked());
        });
    }
}
