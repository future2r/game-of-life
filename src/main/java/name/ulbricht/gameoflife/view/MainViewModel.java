package name.ulbricht.gameoflife.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import java.util.random.RandomGenerator;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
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
import javafx.beans.value.ObservableStringValue;
import javafx.geometry.Point2D;

import name.ulbricht.gameoflife.Messages;
import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Simulation;
import name.ulbricht.gameoflife.pattern.Pattern;
import name.ulbricht.gameoflife.pattern.PatternLibrary;
import name.ulbricht.gameoflife.pattern.RandomFill;
import name.ulbricht.gameoflife.pattern.RleException;
import name.ulbricht.gameoflife.pattern.RleReader;
import name.ulbricht.gameoflife.pattern.RleWriter;
import name.ulbricht.gameoflife.settings.Appearance;
import name.ulbricht.gameoflife.settings.Settings;
import name.ulbricht.gameoflife.settings.WindowState;

/// State and commands of the main window.
public final class MainViewModel {

    /// The lowest speed in generations per second.
    public static final int MIN_SPEED = 1;

    /// The highest speed in generations per second.
    public static final int MAX_SPEED = 60;

    private static final int DEFAULT_DENSITY = 30;
    private static final String FILE_EXTENSION = ".rle";

    private final Simulation simulation = new Simulation();
    private final StepClock clock = new StepClock();

    private final ReadOnlyObjectWrapper<Snapshot> snapshot =
            new ReadOnlyObjectWrapper<>(this, "snapshot", new Snapshot(Generation.EMPTY, 0));
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper(this, "running");
    private final ReadOnlyObjectWrapper<Viewport> viewport =
            new ReadOnlyObjectWrapper<>(this, "viewport", Viewport.INITIAL);
    private final IntegerProperty speed = new SimpleIntegerProperty(this, "speed", Settings.DEFAULTS.speed());
    private final BooleanProperty gridVisible = new SimpleBooleanProperty(this, "gridVisible", true);
    private final BooleanProperty libraryVisible = new SimpleBooleanProperty(this, "libraryVisible", true);
    private final BooleanProperty historyVisible = new SimpleBooleanProperty(this, "historyVisible", true);
    private final ObjectProperty<Appearance> appearance =
            new SimpleObjectProperty<>(this, "appearance", Appearance.SYSTEM);

    private final ReadOnlyObjectWrapper<Rule> rule = new ReadOnlyObjectWrapper<>(this, "rule", Rule.CONWAY);
    private final ReadOnlyObjectWrapper<Pattern> placing = new ReadOnlyObjectWrapper<>(this, "placing");
    private final ObjectProperty<Point2D> pointer = new SimpleObjectProperty<>(this, "pointer");
    private final ReadOnlyObjectWrapper<Path> file = new ReadOnlyObjectWrapper<>(this, "file");
    private final ReadOnlyBooleanWrapper modified = new ReadOnlyBooleanWrapper(this, "modified");
    private final StringBinding title = Bindings.createStringBinding(this::createTitle, this.file, this.modified);

    private Dialogs dialogs;
    private TextClipboard clipboard;
    private Path folder;
    private int density = DEFAULT_DENSITY;

    /// Name and comments of the opened file, kept for saving.
    private String name = "";
    private List<String> comments = List.of();
    /// The rule a new, empty world begins with: the one the user chose last.
    private Rule preferredRule = Rule.CONWAY;

    /// Whether the file holds a later generation than the start state, so that going back makes the world modified.
    private boolean startUnsaved;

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

    /// The position of the pointer in the view, in pixels.
    ///
    /// @return the property; its value is `null` while the pointer is outside of the view
    public ObjectProperty<Point2D> pointerProperty() {
        return this.pointer;
    }

    /// The file the world was opened from or saved to.
    ///
    /// @return the property; its value is `null` if there is no such file
    public ReadOnlyObjectProperty<Path> fileProperty() {
        return this.file.getReadOnlyProperty();
    }

    /// The title of the window: the name of the file and a mark for unsaved changes.
    ///
    /// @return the observable title
    public ObservableStringValue titleProperty() {
        return this.title;
    }

    /// Whether the world contains changes by hand or a start state that are not saved.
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
            if (pattern.cells().population() > 0) {
                edit(this.simulation.getCurrent().with(pattern.centeredAt(center.x(), center.y()).cells()));
                this.modified.set(true);
            }
            cancelPlacing();
        }
    }

    /// Returns the cells the pattern that is being placed would add.
    ///
    /// @return the preview, or empty if nothing is placed or the pointer is outside of the view
    public Optional<Generation> getPreview() {
        final var position = this.pointer.get();
        final var pattern = this.placing.get();
        if (position == null || pattern == null) {
            return Optional.empty();
        }
        final var center = getViewport().toCell(position.getX(), position.getY());
        return Optional.of(pattern.centeredAt(center.x(), center.y()));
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

    /// Shows the pattern the application starts with. The view must have its size already.
    public void showInitialPattern() {
        open(PatternLibrary.load(PatternLibrary.INITIAL_PATTERN), null);
    }

    /// Stops the simulation and fills the visible area with random cells.
    ///
    /// @param density the share of living cells, greater than 0 and at most 1
    /// @param random  the source of random numbers
    public void fillRandomly(final double density, final RandomGenerator random) {
        stop();
        forgetDescription();
        replaceWorld(RandomFill.create(getViewport().visibleCells(), density, random), null);
    }

    /// Returns the current generation as a pattern to save or to copy.
    ///
    /// @return the pattern with the rule, and with the name and the comments of the file it was opened from
    public Pattern toPattern() {
        return new Pattern(this.name, this.comments, this.simulation.getRule(), this.simulation.getCurrent());
    }

    /// Sets how the commands reach the user and the clipboard. Called once, before the first of them is used.
    ///
    /// @param newDialogs   the questions and messages
    /// @param newClipboard the clipboard
    void connect(final Dialogs newDialogs, final TextClipboard newClipboard) {
        this.dialogs = newDialogs;
        this.clipboard = newClipboard;
    }

    /// Takes over stored settings. Window and areas belong to the view and are not evaluated.
    ///
    /// @param settings the settings
    public void applySettings(final Settings settings) {
        this.appearance.set(settings.appearance());
        this.gridVisible.set(settings.gridVisible());
        this.speed.set(Math.clamp(settings.speed(), MIN_SPEED, MAX_SPEED));
        this.preferredRule = settings.rule();
        this.folder = settings.folder().orElse(null);
    }

    /// Returns the current settings to store them.
    ///
    /// @param window  position and size of the window
    /// @param library the state of the library area
    /// @param history the state of the history area
    /// @return the settings
    public Settings getSettings(final WindowState window, final Settings.Area library, final Settings.Area history) {
        return new Settings(Optional.of(window), library, history, this.appearance.get(), this.gridVisible.get(),
                this.speed.get(), this.preferredRule, Optional.ofNullable(this.folder));
    }

    /// Asks what to do with unsaved changes, if there are any, and saves them if the user wants it.
    ///
    /// @return `true` if the world may be given up now
    public boolean confirmUnsavedChanges() {
        if (!this.modified.get()) {
            return true;
        }
        return switch (dialogs().askAboutUnsavedChanges()) {
            case SAVE -> save();
            case DISCARD -> true;
            case CANCEL -> false;
        };
    }

    /// Begins with an empty world, unless the user wants to keep unsaved changes.
    public void newWorld() {
        if (confirmUnsavedChanges()) {
            clear();
        }
    }

    /// Asks for a file and opens it, unless the user wants to keep unsaved changes.
    public void openFile() {
        if (!confirmUnsavedChanges()) {
            return;
        }
        final var source = dialogs().chooseFileToOpen(this.folder);
        if (source == null) {
            return;
        }
        this.folder = source.toAbsolutePath().getParent();
        try {
            open(readFile(source), source);
        } catch (final IOException e) {
            dialogs().showError(Messages.format("file.openFailed", source.getFileName(), describe(e)));
        } catch (final RleException e) {
            dialogs().showError(Messages.format("file.invalid", source.getFileName(), describe(e)));
        }
    }

    /// Saves the current generation to the file of the world. Asks for a file if there is none.
    ///
    /// @return `true` if the world was saved
    public boolean save() {
        return saveTo(this.file.get());
    }

    /// Asks for a file and saves the current generation to it.
    ///
    /// @return `true` if the world was saved
    public boolean saveAs() {
        return saveTo(null);
    }

    /// Copies the current generation to the clipboard.
    public void copy() {
        this.clipboard.setText(RleWriter.write(toPattern()));
    }

    /// Takes a pattern from the clipboard, which then follows the pointer until it is placed.
    public void paste() {
        final var text = this.clipboard.getText();
        if (text == null || text.isBlank()) {
            dialogs().showError(Messages.format("clipboard.empty"));
            return;
        }
        try {
            beginPlacing(RleReader.read(text));
        } catch (final RleException e) {
            dialogs().showError(Messages.format("clipboard.invalid", describe(e)));
        }
    }

    /// Shows what the application is and on which system it runs.
    public void showAbout() {
        dialogs().showAbout(AboutInfo.ofRuntime());
    }

    /// Asks for a density and fills the visible area with random cells, unless the user wants to keep unsaved
    /// changes.
    public void fillRandomly() {
        if (confirmUnsavedChanges()) {
            dialogs().askForDensity(this.density).ifPresent(percent -> {
                this.density = percent;
                fillRandomly(percent / 100.0, new Random());
            });
        }
    }

    private static Pattern readFile(final Path source) throws IOException, RleException {
        if (Files.size(source) > RleReader.MAX_FILE_SIZE) {
            throw new RleException(RleException.Problem.TOO_LARGE, 1);
        }
        return RleReader.read(Files.readAllBytes(source));
    }

    /// Saves the current generation.
    ///
    /// @param target the file, or `null` to ask for one
    /// @return `true` if the world was saved
    private boolean saveTo(final Path target) {
        // the simulation may go on while the dialog is open: save what was visible before
        final var pattern = toPattern();
        final var number = this.simulation.getGenerationNumber();
        if (!RleReader.isReadable(pattern.cells())) {
            dialogs().showError(Messages.format("file.tooLarge", RleReader.MAX_POPULATION, RleReader.MAX_EXTENT));
            return false;
        }
        final var chosen = target != null ? target : chooseTarget();
        if (chosen == null) {
            return false;
        }
        try {
            Files.writeString(chosen, RleWriter.write(pattern));
        } catch (final IOException e) {
            dialogs().showError(Messages.format("file.saveFailed", chosen.getFileName(), describe(e)));
            return false;
        }
        this.file.set(chosen);
        this.modified.set(false);
        this.startUnsaved = number > 0;
        return true;
    }

    /// Asks for a file to save to and makes sure that its name has the extension.
    ///
    /// @return the file, or `null` if the user canceled
    private Path chooseTarget() {
        final var chosen = dialogs().chooseFileToSave(this.folder);
        if (chosen == null) {
            return null;
        }
        this.folder = chosen.toAbsolutePath().getParent();
        final var fileName = chosen.getFileName().toString();
        if (fileName.toLowerCase(Locale.ROOT).endsWith(FILE_EXTENSION)) {
            return chosen;
        }
        // not every system adds the extension, and then it has not asked about this file either
        final var extended = chosen.resolveSibling(fileName + FILE_EXTENSION);
        final var mayBeWritten = !Files.exists(extended) || dialogs().confirmOverwrite(extended);
        return mayBeWritten ? extended : null;
    }

    /// Returns the dialogs to show one of them. The view does not see the mouse button being released over a
    /// dialog, so a stroke ends here.
    private Dialogs dialogs() {
        endStroke();
        return this.dialogs;
    }

    private static String describe(final IOException exception) {
        // the message is often just the file name
        return exception.getClass().getSimpleName() + ", " + exception.getLocalizedMessage();
    }

    private static String describe(final RleException exception) {
        return Messages.format("rle." + exception.getProblem().name(), exception.getLine());
    }

    private String createTitle() {
        final var source = this.file.get();
        final var text = source == null
                ? Messages.format("application.title")
                : Messages.format("application.titleWithFile", source.getFileName());
        return this.modified.get() ? "*" + text : text;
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

    /// Stops the simulation and goes back to the start state. This is a modification again if the start state was
    /// never saved.
    public void reset() {
        stop();
        this.simulation.reset();
        publish();
        if (this.startUnsaved) {
            this.modified.set(true);
        }
    }

    /// Stops the simulation and begins with an empty world and the rule the user chose last.
    public void clear() {
        stop();
        forgetDescription();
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
        drawOrErase(List.of(cell));
    }

    /// Continues the stroke in a straight line. Does nothing if no stroke was begun.
    ///
    /// @param cell the cell the stroke has reached
    public void continueStroke(final Cell cell) {
        if (this.strokeEnd != null && !cell.equals(this.strokeEnd)) {
            final var line = this.strokeEnd.lineTo(cell);
            this.strokeEnd = cell;
            drawOrErase(line);
        }
    }

    /// Ends the stroke. Does nothing if no stroke was begun.
    public void endStroke() {
        if (this.strokeEnd != null) {
            this.strokeEnd = null;
            this.clock.restart();
        }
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
        // the pointer is over another part of the world now, and a line to it is not wanted
        endStroke();
        final var current = getViewport();
        this.viewport.set(this.simulation.getCurrent().bounds().map(current::fitted)
                .orElseGet(() -> Viewport.INITIAL.resized(current.width(), current.height())));
    }

    private void applyRule(final Rule newRule) {
        if (!newRule.equals(this.simulation.getRule())) {
            // the current generation becomes the start state
            this.startUnsaved = false;
        }
        this.simulation.setRule(newRule);
        this.rule.set(newRule);
        publish();
    }

    private void replaceWorld(final Generation world, final Path source) {
        endStroke();
        cancelPlacing();
        edit(world);
        this.file.set(source);
        this.modified.set(false);
        this.startUnsaved = false;
    }

    private void forgetDescription() {
        this.name = "";
        this.comments = List.of();
    }

    private void stop() {
        this.running.set(false);
    }

    private void drawOrErase(final List<Cell> cells) {
        final var current = this.simulation.getCurrent();
        edit(this.erasing ? current.without(cells) : current.with(cells));
        this.modified.set(true);
    }

    private void publish() {
        this.snapshot.set(new Snapshot(this.simulation.getCurrent(), this.simulation.getGenerationNumber()));
    }
}
