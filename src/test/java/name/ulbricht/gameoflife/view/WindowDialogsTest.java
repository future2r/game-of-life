package name.ulbricht.gameoflife.view;

import java.nio.file.Path;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Consumer;

import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static name.ulbricht.gameoflife.view.DialogRobot.answerNextDialog;
import static name.ulbricht.gameoflife.view.FxToolkit.runOnFxThread;
import static name.ulbricht.gameoflife.view.TestWindow.withShownWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Answers the dialogs and looks at their content.
@ExtendWith(FxToolkit.class)
class WindowDialogsTest {

    @Test
    void questionAboutUnsavedChangesReturnsTheAnswer() throws Exception {
        withDialogs(dialogs -> {
            answerNextDialog(ButtonData.YES);
            assertEquals(Dialogs.UnsavedChoice.SAVE, dialogs.askAboutUnsavedChanges());
            answerNextDialog(ButtonData.NO);
            assertEquals(Dialogs.UnsavedChoice.DISCARD, dialogs.askAboutUnsavedChanges());
            answerNextDialog(ButtonData.CANCEL_CLOSE);
            assertEquals(Dialogs.UnsavedChoice.CANCEL, dialogs.askAboutUnsavedChanges());
        });
    }

    @Test
    void questionAboutOverwritingReturnsTheAnswer() throws Exception {
        withDialogs(dialogs -> {
            answerNextDialog(ButtonData.YES);
            assertTrue(dialogs.confirmOverwrite(Path.of("test.rle")));
            answerNextDialog(ButtonData.CANCEL_CLOSE);
            assertFalse(dialogs.confirmOverwrite(Path.of("test.rle")));
        });
    }

    @Test
    void questionAboutTheDensityReturnsTheChosenValue() throws Exception {
        withDialogs(dialogs -> {
            answerNextDialog(ButtonData.OK_DONE);
            assertEquals(OptionalInt.of(40), dialogs.askForDensity(40));
            answerNextDialog(ButtonData.CANCEL_CLOSE);
            assertEquals(OptionalInt.empty(), dialogs.askForDensity(40));
        });
    }

    @Test
    void errorAndAboutDialogCanBeClosed() throws Exception {
        withDialogs(dialogs -> {
            answerNextDialog(ButtonData.OK_DONE);
            dialogs.showError("Error");

            answerNextDialog(ButtonData.CANCEL_CLOSE);
            dialogs.showAbout(AboutInfo.ofRuntime());
        });
    }

    @Test
    void densityPaneShowsTheValueOfItsSlider() throws Exception {
        runOnFxThread(() -> {
            final var pane = new DensityPane(40);
            final var slider = (Slider) pane.getContent().lookup("#slider");
            final var label = (Label) pane.getContent().lookup("#valueLabel");
            assertEquals("40 %", label.getText());

            slider.setValue(62.7);
            assertEquals("62 %", label.getText());
            assertEquals(62, pane.getPercent());
            slider.setValue(100);
            assertEquals(95, pane.getPercent());
        });
    }

    @Test
    void aboutPaneShowsTheValues() throws Exception {
        runOnFxThread(() -> {
            final var pane = new AboutPane(new AboutInfo("Version 1.2.3", "27+36", "27.0.1", "Linux 6.8 (amd64)"));
            final var content = pane.getContent();
            assertEquals("Version 1.2.3", ((Label) content.lookup("#versionLabel")).getText());
            assertEquals("27+36", ((Label) content.lookup("#javaLabel")).getText());
            assertEquals("27.0.1", ((Label) content.lookup("#javaFxLabel")).getText());
            assertEquals("Linux 6.8 (amd64)", ((Label) content.lookup("#operatingSystemLabel")).getText());
            assertEquals(List.of(ButtonData.CANCEL_CLOSE),
                    pane.getButtonTypes().stream().map(ButtonType::getButtonData).toList());
        });
    }

    private static void withDialogs(final Consumer<Dialogs> test) throws Exception {
        withShownWindow(window -> test.accept(new WindowDialogs(window.worldView())));
    }
}
