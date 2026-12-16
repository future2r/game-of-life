/// Game of Life: explores Conway's Game of Life and related rules.
///
/// The only runtime dependency besides the JDK is JavaFX.
module name.ulbricht.gameoflife {
    requires javafx.controls;

    // Only the JavaFX launcher needs access, to create the application class
    exports name.ulbricht.gameoflife to javafx.graphics;
}
