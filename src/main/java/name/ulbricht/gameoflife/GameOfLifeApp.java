package name.ulbricht.gameoflife;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/// The JavaFX application of the Game of Life; [Main] launches it.
///
/// For now it only opens an empty window.
public final class GameOfLifeApp extends Application {

    private static final double WINDOW_WIDTH = 1100;
    private static final double WINDOW_HEIGHT = 720;

    /// Creates the application; JavaFX calls this before [#start(Stage)].
    public GameOfLifeApp() {
        // all set-up happens in start(Stage)
    }

    @Override
    public void start(final Stage primaryStage) {
        primaryStage.setTitle("Game of Life");
        primaryStage.setScene(new Scene(new BorderPane(), WINDOW_WIDTH, WINDOW_HEIGHT));
        primaryStage.show();
    }
}
