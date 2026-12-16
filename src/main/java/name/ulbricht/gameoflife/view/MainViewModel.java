package name.ulbricht.gameoflife.view;

import java.util.List;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Simulation;

/// State and commands of the main window.
public final class MainViewModel {

    /// The lowest speed in generations per second.
    public static final int MIN_SPEED = 1;

    /// The highest speed in generations per second.
    public static final int MAX_SPEED = 60;

    private static final int DEFAULT_SPEED = 10;

    private final Simulation simulation = new Simulation();
    private final StepClock clock = new StepClock();

    private final ReadOnlyObjectWrapper<Snapshot> snapshot =
            new ReadOnlyObjectWrapper<>(this, "snapshot", new Snapshot(Generation.EMPTY, 0));
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running");
    private final ReadOnlyObjectWrapper<Viewport> viewport =
            new ReadOnlyObjectWrapper<>(this, "viewport", Viewport.INITIAL);
    private final IntegerProperty speed = new SimpleIntegerProperty(this, "speed", DEFAULT_SPEED);
    private final BooleanProperty gridVisible = new SimpleBooleanProperty(this, "gridVisible", true);

    /// The cell the current stroke has reached, or `null` while nothing is drawn.
    private Cell strokeEnd;
    private boolean erasing;

    /// A generation together with its number, so that both always change at the same time.
    ///
    /// @param generation the state of the world
    /// @param number     the number of steps since the start state
    public record Snapshot(Generation generation, long number) {
    }

    /// Creates the view model with an empty world.
    public MainViewModel() {
        // all fields have their initial values
    }

    /// The visible generation and its number.
    ///
    /// @return the property
    public ReadOnlyObjectProperty<Snapshot> snapshotProperty() {
        return this.snapshot.getReadOnlyProperty();
    }

    /// Returns the visible generation and its number.
    ///
    /// @return the snapshot
    public Snapshot getSnapshot() {
        return this.snapshot.get();
    }

    /// Whether the simulation is running.
    ///
    /// @return the property
    public ReadOnlyBooleanProperty runningProperty() {
        return this.running.getReadOnlyProperty();
    }

    /// Tells whether the simulation is running.
    ///
    /// @return `true` between start and stop
    public boolean isRunning() {
        return this.running.get();
    }

    /// The visible part of the world.
    ///
    /// @return the property
    public ReadOnlyObjectProperty<Viewport> viewportProperty() {
        return this.viewport.getReadOnlyProperty();
    }

    /// Returns the visible part of the world.
    ///
    /// @return the viewport
    public Viewport getViewport() {
        return this.viewport.get();
    }

    /// The speed in generations per second, from [#MIN_SPEED] to [#MAX_SPEED].
    ///
    /// @return the property
    public IntegerProperty speedProperty() {
        return this.speed;
    }

    /// Whether the grid is shown.
    ///
    /// @return the property
    public BooleanProperty gridVisibleProperty() {
        return this.gridVisible;
    }

    /// Starts the simulation, or stops it if it is running.
    public void toggleRunning() {
        this.clock.restart();
        this.running.set(!this.running.get());
    }

    /// Stops the simulation and computes a single generation.
    public void step() {
        stop();
        this.simulation.step();
        publish();
    }

    /// Stops the simulation and goes back to the start state.
    public void reset() {
        stop();
        this.simulation.reset();
        publish();
    }

    /// Stops the simulation and begins with an empty world.
    public void clear() {
        stop();
        edit(Generation.EMPTY);
        fitView();
    }

    /// Replaces the world, which becomes the new start state.
    ///
    /// @param edited the new state of the world
    public void edit(final Generation edited) {
        this.simulation.edit(edited);
        publish();
    }

    /// Takes the next step if the simulation is running and the step is due. The simulation waits while a
    /// stroke is drawn.
    ///
    /// @param now the time of the frame in nanoseconds
    public void handleFrame(final long now) {
        if (isRunning() && this.strokeEnd == null && this.clock.isStepDue(now, this.speed.get())) {
            this.simulation.step();
            publish();
        }
    }

    /// Begins to draw, or to erase if the first cell is alive.
    ///
    /// @param cell the first cell of the stroke
    public void beginStroke(final Cell cell) {
        this.erasing = this.simulation.getCurrent().isAlive(cell);
        this.strokeEnd = cell;
        apply(List.of(cell));
    }

    /// Continues the stroke in a straight line. Does nothing if no stroke was begun.
    ///
    /// @param cell the cell the stroke has reached
    public void continueStroke(final Cell cell) {
        if (this.strokeEnd != null && !cell.equals(this.strokeEnd)) {
            final var line = this.strokeEnd.lineTo(cell);
            this.strokeEnd = cell;
            apply(line);
        }
    }

    /// Ends the stroke.
    public void endStroke() {
        this.strokeEnd = null;
        this.clock.restart();
    }

    /// Adapts the visible part of the world to the size of the view.
    ///
    /// @param width  the width in pixels
    /// @param height the height in pixels
    public void resizeView(final double width, final double height) {
        this.viewport.set(getViewport().resized(width, height));
    }

    /// Moves the visible part of the world along with the pointer.
    ///
    /// @param deltaX the distance in pixels the pointer moved to the right
    /// @param deltaY the distance in pixels the pointer moved down
    public void dragView(final double deltaX, final double deltaY) {
        this.viewport.set(getViewport().dragged(deltaX, deltaY));
    }

    /// Zooms towards the center of the view.
    ///
    /// @param cellSize the new size of a cell in pixels
    public void zoomView(final double cellSize) {
        this.viewport.set(getViewport().zoomed(cellSize));
    }

    /// Zooms towards a position in the view.
    ///
    /// @param factor  the factor by which the cells grow
    /// @param anchorX the horizontal screen position that keeps its place
    /// @param anchorY the vertical screen position that keeps its place
    public void zoomView(final double factor, final double anchorX, final double anchorY) {
        this.viewport.set(getViewport().zoomed(getViewport().cellSize() * factor, anchorX, anchorY));
    }

    /// Shows the whole world, or the area around (0, 0) if the world is empty.
    public void fitView() {
        final var current = getViewport();
        this.viewport.set(this.simulation.getCurrent().bounds().map(current::fitted)
                .orElseGet(() -> Viewport.INITIAL.resized(current.width(), current.height())));
    }

    private void stop() {
        this.running.set(false);
    }

    private void apply(final List<Cell> cells) {
        final var current = this.simulation.getCurrent();
        edit(this.erasing ? current.without(cells) : current.with(cells));
    }

    private void publish() {
        this.snapshot.set(new Snapshot(this.simulation.getCurrent(), this.simulation.getGenerationNumber()));
    }
}
