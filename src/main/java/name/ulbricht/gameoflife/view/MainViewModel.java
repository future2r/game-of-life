package name.ulbricht.gameoflife.view;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Simulation;
import name.ulbricht.gameoflife.pattern.Pattern;
import name.ulbricht.gameoflife.pattern.RandomFill;
import name.ulbricht.gameoflife.settings.Appearance;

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
    private final BooleanProperty libraryVisible = new SimpleBooleanProperty(this, "libraryVisible", true);
    private final BooleanProperty historyVisible = new SimpleBooleanProperty(this, "historyVisible", true);
    private final ObjectProperty<Appearance> appearance =
            new SimpleObjectProperty<>(this, "appearance", Appearance.SYSTEM);

    private final ReadOnlyObjectWrapper<Rule> rule = new ReadOnlyObjectWrapper<>(this, "rule", Rule.CONWAY);
    private final ReadOnlyObjectWrapper<Pattern> placing = new ReadOnlyObjectWrapper<>(this, "placing");
    private final ObjectProperty<Cell> pointer = new SimpleObjectProperty<>(this, "pointer");
    private final ReadOnlyObjectWrapper<Path> file = new ReadOnlyObjectWrapper<>(this, "file");
    private final ReadOnlyBooleanWrapper modified = new ReadOnlyBooleanWrapper(this, "modified");

    /// Name and comments of the opened file, kept for saving.
    private String name = "";
    private List<String> comments = List.of();
    private Rule preferredRule = Rule.CONWAY;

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

    /// Whether the library is shown.
    ///
    /// @return the property
    public BooleanProperty libraryVisibleProperty() {
        return this.libraryVisible;
    }

    /// Whether the population history is shown.
    ///
    /// @return the property
    public BooleanProperty historyVisibleProperty() {
        return this.historyVisible;
    }

    /// The color scheme.
    ///
    /// @return the property
    public ObjectProperty<Appearance> appearanceProperty() {
        return this.appearance;
    }

    /// Returns the population of the latest generations.
    ///
    /// @return the values, oldest first; they change together with the snapshot
    public List<Integer> getPopulationHistory() {
        return this.simulation.getPopulationHistory();
    }

    /// Returns the rule a new, empty world begins with: the one the user chose last.
    ///
    /// @return the rule
    public Rule getPreferredRule() {
        return this.preferredRule;
    }

    /// Sets the rule a new, empty world begins with, without changing the current world.
    ///
    /// @param preferredRule the rule
    public void setPreferredRule(final Rule preferredRule) {
        this.preferredRule = preferredRule;
    }

    /// The rule of the simulation.
    ///
    /// @return the property; [#changeRule(Rule)] changes it
    public ReadOnlyObjectProperty<Rule> ruleProperty() {
        return this.rule.getReadOnlyProperty();
    }

    /// The pattern that follows the pointer until it is placed.
    ///
    /// @return the property; its value is `null` while nothing is placed
    public ReadOnlyObjectProperty<Pattern> placingProperty() {
        return this.placing.getReadOnlyProperty();
    }

    /// The cell under the pointer.
    ///
    /// @return the property; its value is `null` while the pointer is outside of the world
    public ObjectProperty<Cell> pointerProperty() {
        return this.pointer;
    }

    /// The file the world was opened from or saved to.
    ///
    /// @return the property; its value is `null` if there is no such file
    public ReadOnlyObjectProperty<Path> fileProperty() {
        return this.file.getReadOnlyProperty();
    }

    /// Whether cells were drawn or placed since the world was last opened or saved.
    ///
    /// @return the property
    public ReadOnlyBooleanProperty modifiedProperty() {
        return this.modified.getReadOnlyProperty();
    }

    /// Changes the rule at the request of the user. The current generation becomes the new start state.
    ///
    /// @param newRule the rule
    public void changeRule(final Rule newRule) {
        this.preferredRule = newRule;
        applyRule(newRule);
    }

    /// Lets a pattern follow the pointer until it is placed or the placing is canceled.
    ///
    /// @param pattern the pattern to place
    public void beginPlacing(final Pattern pattern) {
        this.placing.set(pattern);
    }

    /// Stops placing without changing the world.
    public void cancelPlacing() {
        this.placing.set(null);
    }

    /// Adds the cells of the pattern that is being placed to the world. Does nothing if there is none.
    ///
    /// @param center the cell the center of the pattern comes to
    public void place(final Cell center) {
        final var pattern = this.placing.get();
        if (pattern != null) {
            edit(this.simulation.getCurrent().with(pattern.centeredAt(center.x(), center.y()).cells()));
            this.modified.set(true);
            cancelPlacing();
        }
    }

    /// Returns the cells the pattern that is being placed would add.
    ///
    /// @return the preview, or empty if nothing is placed or the pointer is outside of the world
    public Optional<Generation> getPreview() {
        final var center = this.pointer.get();
        final var pattern = this.placing.get();
        return center == null || pattern == null
                ? Optional.empty()
                : Optional.of(pattern.centeredAt(center.x(), center.y()));
    }

    /// Stops the simulation and shows a pattern with its rule as the new world.
    ///
    /// @param pattern the new world
    /// @param source  the file it comes from, or `null`
    public void open(final Pattern pattern, final Path source) {
        stop();
        this.name = pattern.name();
        this.comments = pattern.comments();
        applyRule(pattern.rule());
        replaceWorld(pattern.centeredAt(0, 0), source);
        fitView();
    }

    /// Stops the simulation and fills the visible area with random cells.
    ///
    /// @param density the share of living cells, greater than 0 and at most 1
    /// @param random  the source of random numbers
    public void fillRandomly(final double density, final RandomGenerator random) {
        stop();
        this.name = "";
        this.comments = List.of();
        replaceWorld(RandomFill.create(getViewport().visibleCells(), density, random), null);
    }

    /// Returns the current generation as a pattern to save or to copy.
    ///
    /// @return the pattern with the rule, and with the name and the comments of the file it was opened from
    public Pattern toPattern() {
        return new Pattern(this.name, this.comments, this.simulation.getRule(), this.simulation.getCurrent());
    }

    /// Records that the world was saved.
    ///
    /// @param target the file it was saved to
    public void markSaved(final Path target) {
        this.file.set(target);
        this.modified.set(false);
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

    /// Stops the simulation and begins with an empty world and the rule the user chose last.
    public void clear() {
        stop();
        this.name = "";
        this.comments = List.of();
        applyRule(this.preferredRule);
        replaceWorld(Generation.EMPTY, null);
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

    private void applyRule(final Rule newRule) {
        this.simulation.setRule(newRule);
        this.rule.set(newRule);
        publish();
    }

    private void replaceWorld(final Generation world, final Path source) {
        cancelPlacing();
        edit(world);
        this.file.set(source);
        this.modified.set(false);
    }

    private void stop() {
        this.running.set(false);
    }

    private void apply(final List<Cell> cells) {
        final var current = this.simulation.getCurrent();
        edit(this.erasing ? current.without(cells) : current.with(cells));
        this.modified.set(true);
    }

    private void publish() {
        this.snapshot.set(new Snapshot(this.simulation.getCurrent(), this.simulation.getGenerationNumber()));
    }
}
