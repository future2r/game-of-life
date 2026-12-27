package name.ulbricht.gameoflife.view;

import java.util.OptionalInt;

import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Worlds;

import static name.ulbricht.gameoflife.view.TestWindow.withWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Uses the commands of the menus that work without files.
@ExtendWith(FxToolkit.class)
class MenuCommandsTest {

    @Test
    void copiedWorldCanBePasted() throws Exception {
        withWindow(window -> {
            window.viewModel().edit(Worlds.GLIDER);
            window.fireMenuItem("Copy world");
            window.fireMenuItem("Paste pattern");
            assertEquals(Worlds.GLIDER, window.viewModel().placingProperty().get().cells());

            window.viewModel().cancelPlacing();
            final var content = new ClipboardContent();
            content.putString("no pattern");
            Clipboard.getSystemClipboard().setContent(content);
            window.fireMenuItem("Paste pattern");
            assertTrue(window.dialogs().getError().contains("Line 1"));
            assertNull(window.viewModel().placingProperty().get());
        });
    }

    @Test
    void randomFillUsesTheChosenDensity() throws Exception {
        withWindow(window -> {
            window.fireMenuItem("Random fill…");
            assertEquals(Generation.EMPTY, window.generation());
            window.dialogs().setDensity(OptionalInt.of(50));
            window.fireMenuItem("Random fill…");
            final var visible = window.viewModel().getViewport().visibleCells();
            assertEquals(0.5, (double) window.generation().population() / visible.width() / visible.height(), 0.05);
            window.fireMenuItem("Random fill…");
            assertEquals(50, window.dialogs().getOfferedDensity());
        });
    }

    @Test
    void helpMenuShowsTheAboutDialog() throws Exception {
        withWindow(window -> {
            window.fireMenuItem("About Game of Life…");
            assertEquals(AboutInfo.ofRuntime(), window.dialogs().getAbout());
        });
    }
}
