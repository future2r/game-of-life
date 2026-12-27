package name.ulbricht.gameoflife.view;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.DialogPane;
import javafx.stage.Window;

/// Operates dialogs in the place of the user.
public final class DialogRobot {

    private DialogRobot() {
    }

    /// Presses a button of the dialog that is shown next. Showing it blocks until then.
    public static void answerNextDialog(final ButtonData answer) {
        Platform.runLater(() -> {
            final var dialog = Window.getWindows().stream().map(window -> window.getScene().getRoot())
                    .filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().orElseThrow();
            final var type = dialog.getButtonTypes().stream()
                    .filter(button -> button.getButtonData() == answer).findFirst().orElseThrow();
            ((Button) dialog.lookupButton(type)).fire();
        });
    }
}
