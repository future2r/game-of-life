/// Game of Life: explores Conway's Game of Life and related rules.
///
/// The only runtime dependency besides the JDK is JavaFX.
module name.ulbricht.gameoflife {
    requires java.prefs;

    requires javafx.controls;
    requires javafx.fxml;

    // Only the JavaFX launcher needs access, to create the application class
    exports name.ulbricht.gameoflife to javafx.graphics;

    opens name.ulbricht.gameoflife.view to javafx.fxml;
}
