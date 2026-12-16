package name.ulbricht.gameoflife.view;

import java.io.IOException;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import name.ulbricht.gameoflife.Messages;

/// Loads the content of the main window.
public final class MainView {

    private MainView() {
    }

    /// Loads the main view from its FXML file.
    ///
    /// @return the root node
    /// @throws IOException if the FXML file cannot be loaded
    public static Parent load() throws IOException {
        return createLoader().load();
    }

    /// Creates the loader; tests use it to get hold of the view model as well.
    static FXMLLoader createLoader() {
        return new FXMLLoader(MainView.class.getResource("MainView.fxml"), Messages.getBundle());
    }
}
