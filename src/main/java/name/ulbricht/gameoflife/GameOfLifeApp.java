package name.ulbricht.gameoflife;

import java.io.IOException;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

import name.ulbricht.gameoflife.view.MainView;

/// The JavaFX application of the Game of Life; [Main] launches it.
public final class GameOfLifeApp extends Application {

    private static final double WINDOW_WIDTH = 1100;
    private static final double WINDOW_HEIGHT = 720;
    private static final double MIN_WINDOW_WIDTH = 720;
    private static final double MIN_WINDOW_HEIGHT = 360;

    /// Creates the application; JavaFX calls this before [#start(Stage)].
    public GameOfLifeApp() {
        // all set-up happens in start(Stage)
    }

    @Override
    public void start(final Stage primaryStage) throws IOException {
        // On small or highly scaled screens, leave room for the title bar and the taskbar.
        final var screen = Screen.getPrimary().getVisualBounds();
        primaryStage.setScene(new Scene(MainView.load(),
                Math.min(WINDOW_WIDTH, screen.getWidth() * 0.9), Math.min(WINDOW_HEIGHT, screen.getHeight() * 0.85)));
        primaryStage.setTitle(Messages.format("application.title"));
        primaryStage.setMinWidth(MIN_WINDOW_WIDTH);
        primaryStage.setMinHeight(MIN_WINDOW_HEIGHT);
        primaryStage.show();
    }
}
