package name.ulbricht.gameoflife.view;

import java.util.List;

import javafx.css.CssMetaData;
import javafx.css.SimpleStyleableObjectProperty;
import javafx.css.Styleable;
import javafx.css.StyleableObjectProperty;
import javafx.css.StyleablePropertyFactory;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;

/// Shows the visible part of the world and lets the user draw, move and zoom with the mouse.
///
/// The colors come from the style sheet: `-world-cell-color`, `-world-grid-color` and the ordinary
/// background of the region.
public final class WorldView extends Region {

    private static final StyleablePropertyFactory<WorldView> STYLES =
            new StyleablePropertyFactory<>(Region.getClassCssMetaData());
    private static final CssMetaData<WorldView, Color> CELL_COLOR =
            STYLES.createColorCssMetaData("-world-cell-color", view -> view.cellColor, Color.BLACK);
    private static final CssMetaData<WorldView, Color> GRID_COLOR =
            STYLES.createColorCssMetaData("-world-grid-color", view -> view.gridColor, Color.LIGHTGRAY);

    private static final double ZOOM_PER_SCROLL_PIXEL = 1.0025;

    private static final double PREVIEW_OPACITY = 0.45;

    /// The grid is invisible at the first cell size and fully visible from the second one on.
    private static final double GRID_HIDDEN_SIZE = 4;
    private static final double GRID_VISIBLE_SIZE = 8;

    private final Canvas canvas = new Canvas();
    private final StyleableObjectProperty<Color> cellColor =
            new SimpleStyleableObjectProperty<>(CELL_COLOR, this, "cellColor", Color.BLACK);
    private final StyleableObjectProperty<Color> gridColor =
            new SimpleStyleableObjectProperty<>(GRID_COLOR, this, "gridColor", Color.LIGHTGRAY);

    private MainViewModel viewModel;

    /// The last position of the pointer while the world is moved, or `null`.
    private Point2D dragPosition;

    /// Creates a view without content; [#setViewModel(MainViewModel)] completes it.
    public WorldView() {
        getStyleClass().add("world-view");
        setFocusTraversable(true);
        getChildren().add(this.canvas);
    }

    /// Connects the view with the state it shows and changes. Called once.
    ///
    /// @param viewModel the view model
    void setViewModel(final MainViewModel viewModel) {
        this.viewModel = viewModel;

        // a layout is done at most once per frame, however many changes there are
        viewModel.snapshotProperty().subscribe(this::requestLayout);
        viewModel.viewportProperty().subscribe(this::requestLayout);
        viewModel.gridVisibleProperty().subscribe(this::requestLayout);
        viewModel.placingProperty().subscribe(this::requestLayout);
        viewModel.pointerProperty().subscribe(_ -> showPointer());
        this.cellColor.subscribe(this::requestLayout);
        this.gridColor.subscribe(this::requestLayout);

        widthProperty().subscribe(() -> viewModel.resizeView(getWidth(), getHeight()));
        heightProperty().subscribe(() -> viewModel.resizeView(getWidth(), getHeight()));

        setOnMouseMoved(this::updatePointer);
        setOnMouseExited(_ -> viewModel.pointerProperty().set(null));
        setOnMousePressed(this::handleMousePressed);
        setOnMouseDragged(this::handleMouseDragged);
        setOnMouseReleased(this::handleMouseReleased);
        setOnScroll(this::handleScroll);
    }

    /// Returns the style sheet properties of this class.
    ///
    /// @return the properties, including those of the super class
    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return STYLES.getCssMetaData();
    }

    @Override
    public List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
        return getClassCssMetaData();
    }

    @Override
    protected void layoutChildren() {
        this.canvas.setWidth(getWidth());
        this.canvas.setHeight(getHeight());
        final var graphics = this.canvas.getGraphicsContext2D();
        // clearing leaves the background to the style sheet
        graphics.clearRect(0, 0, getWidth(), getHeight());
        if (this.viewModel != null) {
            drawCells(graphics, this.viewModel.getSnapshot().generation());
            this.viewModel.getPreview().ifPresent(preview -> {
                graphics.setGlobalAlpha(PREVIEW_OPACITY);
                drawCells(graphics, preview);
                graphics.setGlobalAlpha(1);
            });
            drawGrid(graphics);
        }
    }

    private void drawCells(final GraphicsContext graphics, final Generation generation) {
        final var viewport = this.viewModel.getViewport();
        final var first = viewport.toCell(0, 0);
        final var last = viewport.toCell(getWidth(), getHeight());
        graphics.setFill(this.cellColor.get());
        for (final var cell : generation.cells()) {
            if (cell.x() >= first.x() && cell.x() <= last.x() && cell.y() >= first.y() && cell.y() <= last.y()) {
                // snapped edges keep the cells sharp and without gaps at every zoom
                final var left = snapPositionX(viewport.toScreenX(cell.x()));
                final var top = snapPositionY(viewport.toScreenY(cell.y()));
                graphics.fillRect(left, top, snapPositionX(viewport.toScreenX(cell.x() + 1)) - left,
                        snapPositionY(viewport.toScreenY(cell.y() + 1)) - top);
            }
        }
    }

    private void drawGrid(final GraphicsContext graphics) {
        final var viewport = this.viewModel.getViewport();
        final var opacity = Math.clamp(
                (viewport.cellSize() - GRID_HIDDEN_SIZE) / (GRID_VISIBLE_SIZE - GRID_HIDDEN_SIZE), 0.0, 1.0);
        if (opacity == 0 || !this.viewModel.gridVisibleProperty().get()) {
            return;
        }
        final var first = viewport.toCell(0, 0);
        final var last = viewport.toCell(getWidth(), getHeight());
        graphics.setFill(this.gridColor.get().deriveColor(0, 1, 1, opacity));
        for (var x = first.x(); x <= last.x(); x++) {
            graphics.fillRect(snapPositionX(viewport.toScreenX(x)), 0, 1, getHeight());
        }
        for (var y = first.y(); y <= last.y(); y++) {
            graphics.fillRect(0, snapPositionY(viewport.toScreenY(y)), getWidth(), 1);
        }
    }

    private Cell toCell(final MouseEvent event) {
        return this.viewModel.getViewport().toCell(event.getX(), event.getY());
    }

    private void updatePointer(final MouseEvent event) {
        this.viewModel.pointerProperty().set(new Point2D(event.getX(), event.getY()));
    }

    private void showPointer() {
        if (this.viewModel.placingProperty().get() != null) {
            requestLayout();
        }
    }

    private void handleMousePressed(final MouseEvent event) {
        requestFocus();
        if (event.getButton() == MouseButton.PRIMARY) {
            // the release of the right button is missing if it came over a dialog
            endDrag();
            final var cell = toCell(event);
            if (this.viewModel.placingProperty().get() != null) {
                this.viewModel.place(cell);
            } else {
                this.viewModel.beginStroke(cell);
            }
        } else if (event.getButton() == MouseButton.SECONDARY) {
            this.dragPosition = new Point2D(event.getX(), event.getY());
            setCursor(Cursor.CLOSED_HAND);
        }
    }

    private void handleMouseDragged(final MouseEvent event) {
        if (this.dragPosition != null) {
            final var position = new Point2D(event.getX(), event.getY());
            final var distance = position.subtract(this.dragPosition);
            this.dragPosition = position;
            this.viewModel.dragView(distance.getX(), distance.getY());
        } else {
            this.viewModel.continueStroke(toCell(event));
        }
        updatePointer(event);
    }

    private void handleMouseReleased(final MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY) {
            this.viewModel.endStroke();
        } else if (event.getButton() == MouseButton.SECONDARY) {
            endDrag();
        }
    }

    private void endDrag() {
        this.dragPosition = null;
        setCursor(null);
    }

    private void handleScroll(final ScrollEvent event) {
        this.viewModel.zoomView(Math.pow(ZOOM_PER_SCROLL_PIXEL, event.getDeltaY()), event.getX(), event.getY());
        event.consume();
    }
}
