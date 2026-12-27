package name.ulbricht.gameoflife.view;

import java.util.List;

import javafx.event.EventType;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Point2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuBar;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;

/// The content of the main window in a scene, operated by a test. All methods need the JavaFX thread, except
/// [#withWindow(Action)] and [#withShownWindow(Action)], which change to it.
final class TestWindow {

    /// The colors of the light style sheet.
    static final int LIGHT_CELL_COLOR = 0xff1f6fb5;
    static final int LIGHT_BACKGROUND_COLOR = 0xfffbfbfb;

    private static final int WIDTH = 1100;
    private static final int HEIGHT = 720;

    private final MainViewModel viewModel;
    private final Scene scene;
    private final WorldView worldView;
    private final FXMLLoader loader;
    private final FixedDialogs dialogs = new FixedDialogs();

    /// What a test does with a window.
    @FunctionalInterface
    interface Action {

        void accept(TestWindow window) throws Exception;
    }

    TestWindow() throws Exception {
        this.loader = MainView.load();
        final Parent root = this.loader.getRoot();
        this.scene = new Scene(root, WIDTH, HEIGHT);
        this.viewModel = control("viewModel");
        this.viewModel.connect(this.dialogs, TextClipboard.ofSystem());
        this.worldView = control("worldView");
        layout();
    }

    /// Runs a test on the JavaFX thread with a window that is not shown.
    static void withWindow(final Action test) throws Exception {
        FxToolkit.runOnFxThread(() -> test.accept(new TestWindow()));
    }

    /// Runs a test on the JavaFX thread with a window that is shown (on the headless platform) and closed
    /// afterwards. Only such a window has a working focus and reacts to the keys of the menus.
    static void withShownWindow(final Action test) throws Exception {
        withWindow(window -> {
            final var stage = window.show();
            try {
                test.accept(window);
            } finally {
                stage.close();
            }
        });
    }

    Stage show() {
        final var stage = new Stage();
        stage.setScene(this.scene);
        stage.show();
        return stage;
    }

    void layout() {
        this.scene.getRoot().applyCss();
        this.scene.getRoot().layout();
    }

    MainViewModel viewModel() {
        return this.viewModel;
    }

    Scene scene() {
        return this.scene;
    }

    WorldView worldView() {
        return this.worldView;
    }

    FixedDialogs dialogs() {
        return this.dialogs;
    }

    Generation generation() {
        return this.viewModel.getSnapshot().generation();
    }

    Rule rule() {
        return this.viewModel.ruleProperty().get();
    }

    String title() {
        return this.viewModel.titleProperty().get();
    }

    @SuppressWarnings("unchecked")
    <T> T control(final String id) {
        return (T) this.loader.getNamespace().get(id);
    }

    String text(final String id) {
        return this.<Label>control(id).getText();
    }

    LibraryView library() {
        return control("libraryView");
    }

    ComboBox<Rule> ruleField() {
        return control("ruleField");
    }

    void chooseFromLibrary(final String name) {
        final var tree = library().getTree();
        final var pattern = tree.getRoot().getChildren().stream()
                .flatMap(category -> category.getChildren().stream())
                .filter(item -> item.getValue().text().equals(name))
                .findFirst().orElseThrow(() -> new AssertionError("No pattern " + name));
        tree.getSelectionModel().select(pattern);
        tree.fireEvent(InputEvents.key(KeyEvent.KEY_PRESSED, KeyCode.ENTER));
    }

    void fireMenuItem(final String text) {
        final var menuBar = (MenuBar) this.scene.getRoot().lookup(".menu-bar");
        menuBar.getMenus().stream().flatMap(menu -> menu.getItems().stream())
                .filter(item -> item.getText() != null && item.getText().replace("_", "").equals(text))
                .findFirst().orElseThrow().fire();
    }

    /// Draws or erases a line of cells with the left button.
    void draw(final Cell first, final Cell last) {
        press(MouseButton.PRIMARY, first);
        drag(MouseButton.PRIMARY, last);
        release(MouseButton.PRIMARY, last);
    }

    void click(final Cell cell) {
        press(MouseButton.PRIMARY, cell);
        release(MouseButton.PRIMARY, cell);
    }

    void move(final Cell cell) {
        fire(MouseEvent.MOUSE_MOVED, MouseButton.NONE, cell);
    }

    void press(final MouseButton button, final Cell cell) {
        fire(MouseEvent.MOUSE_PRESSED, button, cell);
    }

    void drag(final MouseButton button, final Cell cell) {
        fire(MouseEvent.MOUSE_DRAGGED, button, cell);
    }

    void release(final MouseButton button, final Cell cell) {
        fire(MouseEvent.MOUSE_RELEASED, button, cell);
    }

    /// Fires a mouse event at a position in the world view.
    void fire(final EventType<MouseEvent> type, final MouseButton button, final double x, final double y) {
        // new events take their position in the scene; the node gets it in its own coordinates
        final var point = this.worldView.localToScene(x, y);
        this.worldView.fireEvent(InputEvents.mouse(type, button, point.getX(), point.getY()));
    }

    /// Presses and releases a key.
    void type(final KeyCode key) {
        for (final var type : List.of(KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED)) {
            fireAtFocus(InputEvents.key(type, key));
        }
    }

    void typeCtrl(final KeyCode key) {
        fireAtFocus(InputEvents.ctrlKey(key));
    }

    void typeCtrlShift(final KeyCode key) {
        fireAtFocus(InputEvents.ctrlShiftKey(key));
    }

    /// Returns a position in the scene, measured from the upper left corner of a cell.
    Point2D positionOf(final Cell cell, final double offset) {
        final var viewport = this.viewModel.getViewport();
        return this.worldView.localToScene(
                this.worldView.snapPositionX(viewport.toScreenX(cell.x())) + offset,
                this.worldView.snapPositionY(viewport.toScreenY(cell.y())) + offset);
    }

    /// Renders the scene and returns the color in the middle of a cell.
    int colorInCell(final Cell cell) {
        return colorAt(positionOf(cell, this.viewModel.getViewport().cellSize() / 2));
    }

    /// Renders the scene and returns the color at a position.
    int colorAt(final Point2D position) {
        return snapshot().getPixelReader().getArgb((int) position.getX(), (int) position.getY());
    }

    WritableImage snapshot() {
        return this.scene.snapshot(null);
    }

    private void fireAtFocus(final KeyEvent event) {
        this.scene.getFocusOwner().fireEvent(event);
    }

    private void fire(final EventType<MouseEvent> type, final MouseButton button, final Cell cell) {
        final var viewport = this.viewModel.getViewport();
        final var center = viewport.cellSize() / 2;
        fire(type, button, viewport.toScreenX(cell.x()) + center, viewport.toScreenY(cell.y()) + center);
    }
}
