package name.ulbricht.gameoflife.view;

import javafx.event.EventType;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;

/// Creates the events of mouse and keyboard. Positions are measured in the scene.
public final class InputEvents {

    private InputEvents() {
    }

    /// Creates an event of a single click or of a movement; the button counts as held down.
    public static MouseEvent mouse(final EventType<MouseEvent> type, final MouseButton button, final double x,
            final double y) {
        return new MouseEvent(type, x, y, 0, 0, button, 1,
                false, false, false, false,
                button == MouseButton.PRIMARY, false, button == MouseButton.SECONDARY, false, false, false, null);
    }

    /// Creates an event of the mouse wheel.
    static ScrollEvent scroll(final double x, final double y, final double deltaY) {
        return new ScrollEvent(ScrollEvent.SCROLL, x, y, 0, 0,
                false, false, false, false, false, false, 0, deltaY, 0, deltaY,
                ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null);
    }

    /// Creates an event of a key without modifiers.
    public static KeyEvent key(final EventType<KeyEvent> type, final KeyCode code) {
        return new KeyEvent(type, "", "", code, false, false, false, false);
    }

    /// Creates the event of a key pressed together with Ctrl.
    static KeyEvent ctrlKey(final KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, true, false, false);
    }

    /// Creates the event of a key pressed together with Ctrl and Shift.
    static KeyEvent ctrlShiftKey(final KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, true, true, false, false);
    }
}
