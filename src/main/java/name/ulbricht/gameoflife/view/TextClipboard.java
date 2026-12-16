package name.ulbricht.gameoflife.view;

import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

/// A clipboard for text. Tests replace it, as the one of the system needs a running JavaFX.
interface TextClipboard {

    /// Returns the text of the clipboard.
    ///
    /// @return the text, or `null` if there is none
    String getText();

    /// Replaces the content of the clipboard.
    ///
    /// @param text the new content
    void setText(String text);

    /// Returns the clipboard of the system.
    ///
    /// @return the clipboard; it must be used on the JavaFX thread
    static TextClipboard ofSystem() {
        return new TextClipboard() {

            @Override
            public String getText() {
                return Clipboard.getSystemClipboard().getString();
            }

            @Override
            public void setText(final String text) {
                final var content = new ClipboardContent();
                content.putString(text);
                Clipboard.getSystemClipboard().setContent(content);
            }
        };
    }
}
