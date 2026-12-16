package name.ulbricht.gameoflife.view;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.SplitPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;

import name.ulbricht.gameoflife.Messages;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.pattern.PatternLibrary;
import name.ulbricht.gameoflife.pattern.RleException;
import name.ulbricht.gameoflife.pattern.RleReader;
import name.ulbricht.gameoflife.pattern.RleWriter;

/// Connects the controls of the main window with the [MainViewModel].
public final class MainViewController {

    private static final PseudoClass RUNNING = PseudoClass.getPseudoClass("running");
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");
    private static final String FILE_EXTENSION = ".rle";
    private static final int DEFAULT_DENSITY = 30;

    /// The keys of the menu that a text field needs for itself.
    private static final Set<KeyCode> TEXT_KEYS =
            EnumSet.of(KeyCode.SPACE, KeyCode.PERIOD, KeyCode.HOME, KeyCode.F, KeyCode.G);

    @FXML
    private MainViewModel viewModel;

    @FXML
    private BorderPane rootPane;

    @FXML
    private CheckMenuItem libraryMenuItem;
    @FXML
    private CheckMenuItem gridMenuItem;
    @FXML
    private MenuItem runMenuItem;

    @FXML
    private Button newButton;
    @FXML
    private Button openButton;
    @FXML
    private Button saveButton;
    @FXML
    private ToggleButton libraryButton;
    @FXML
    private Button runButton;
    @FXML
    private Button stepButton;
    @FXML
    private Button resetButton;
    @FXML
    private Slider speedSlider;
    @FXML
    private Label speedLabel;

    @FXML
    private ComboBox<Rule> ruleField;

    @FXML
    private SplitPane splitPane;
    @FXML
    private LibraryView libraryView;
    @FXML
    private WorldView worldView;

    @FXML
    private Label generationLabel;
    @FXML
    private Label populationLabel;
    @FXML
    private Label extentLabel;
    @FXML
    private Label hintLabel;
    @FXML
    private Button fitButton;
    @FXML
    private Slider zoomSlider;
    @FXML
    private Label zoomLabel;

    private final AnimationTimer timer = new AnimationTimer() {

        @Override
        public void handle(final long now) {
            MainViewController.this.viewModel.handleFrame(now);
        }
    };

    private Dialogs dialogs;
    private Path folder;
    private int density = DEFAULT_DENSITY;
    private double dividerPosition;

    /// Creates the controller; called by the FXML loader.
    public MainViewController() {
        // the set-up happens in initialize()
    }

    @FXML
    private void initialize() {
        this.worldView.setViewModel(this.viewModel);
        this.gridMenuItem.selectedProperty().bindBidirectional(this.viewModel.gridVisibleProperty());
        this.viewModel.runningProperty().subscribe(this::showRunning);
        this.viewModel.snapshotProperty().subscribe(this::showStatistics);
        this.dialogs = new WindowDialogs(this.worldView);
        initializeLibrary();
        initializePlacing();
        initializeRule();
        initializeSpeed();
        initializeZoom();
        keepFocusOnWorld();
    }

    private void initializeSpeed() {
        this.speedSlider.setMin(MainViewModel.MIN_SPEED);
        this.speedSlider.setMax(MainViewModel.MAX_SPEED);
        this.speedSlider.valueProperty().bindBidirectional(this.viewModel.speedProperty());
        this.viewModel.speedProperty().subscribe(speed ->
                this.speedLabel.setText(Messages.format("speed.value", speed)));
    }

    /// The zoom slider has a logarithmic scale: each step changes the cell size by the same factor.
    private void initializeZoom() {
        this.zoomSlider.setMin(Math.log(Viewport.MIN_CELL_SIZE));
        this.zoomSlider.setMax(Math.log(Viewport.MAX_CELL_SIZE));
        this.viewModel.viewportProperty().subscribe(viewport -> {
            this.zoomSlider.setValue(Math.log(viewport.cellSize()));
            this.zoomLabel.setText(Messages.format("zoom.value", viewport.cellSize()));
        });
        this.zoomSlider.valueProperty().subscribe(value -> {
            // not for a value that was just set from the viewport
            if (value.doubleValue() != Math.log(this.viewModel.getViewport().cellSize())) {
                this.viewModel.zoomView(Math.exp(value.doubleValue()));
            }
        });
    }

    /// Returns the focus to the world after a control was used with the mouse. A focused button or slider
    /// would react to the keys of the menu, such as space and home.
    private void keepFocusOnWorld() {
        for (final var control : List.of(this.newButton, this.openButton, this.saveButton,
                this.libraryButton, this.runButton, this.stepButton, this.resetButton, this.speedSlider,
                this.fitButton, this.zoomSlider)) {
            control.addEventFilter(MouseEvent.MOUSE_RELEASED,
                    _ -> Platform.runLater(this.worldView::requestFocus));
        }
    }

    private void showRunning(final boolean running) {
        final var text = Messages.format(running ? "simulation.stop" : "simulation.start");
        this.runMenuItem.setText(text);
        this.runButton.setAccessibleText(text);
        this.runButton.getTooltip().setText(text);
        this.runButton.pseudoClassStateChanged(RUNNING, running);
        if (running) {
            this.timer.start();
        } else {
            this.timer.stop();
        }
    }

    private void showStatistics(final MainViewModel.Snapshot snapshot) {
        final var generation = snapshot.generation();
        this.generationLabel.setText(Messages.format("status.generation", snapshot.number()));
        this.populationLabel.setText(Messages.format("status.population", generation.population()));
        this.extentLabel.setText(generation.bounds()
                .map(bounds -> Messages.format("status.extent", bounds.width(), bounds.height()))
                .orElseGet(() -> Messages.format("status.extent", 0, 0)));
    }

    /// The title of the window: the name of the file and a mark for unsaved changes.
    ///
    /// @return the observable title
    public ObservableValue<String> titleProperty() {
        final var file = this.viewModel.fileProperty();
        final var modified = this.viewModel.modifiedProperty();
        return Bindings.createStringBinding(() -> (modified.get() ? "*" : "") + (file.get() == null
                ? Messages.format("application.title")
                : Messages.format("application.titleWithFile", file.get().getFileName())), file, modified);
    }

    /// Shows the pattern the application starts with. The view must have its size already.
    public void showInitialPattern() {
        this.viewModel.open(PatternLibrary.load(PatternLibrary.INITIAL_PATTERN), null);
    }

    /// Asks what to do with unsaved changes, if there are any, and saves them if the user wants it.
    ///
    /// @return `true` if the world may be given up now
    public boolean confirmUnsavedChanges() {
        if (!this.viewModel.modifiedProperty().get()) {
            return true;
        }
        return switch (this.dialogs.askAboutUnsavedChanges()) {
            case SAVE -> save(this.viewModel.fileProperty().get());
            case DISCARD -> true;
            case CANCEL -> false;
        };
    }

    /// Replaces the dialogs; for tests.
    void setDialogs(final Dialogs dialogs) {
        this.dialogs = dialogs;
    }

    private void initializeLibrary() {
        this.libraryMenuItem.selectedProperty().bindBidirectional(this.viewModel.libraryVisibleProperty());
        this.libraryButton.selectedProperty().bindBidirectional(this.viewModel.libraryVisibleProperty());
        this.viewModel.libraryVisibleProperty().subscribe(this::showLibrary);
        this.libraryView.setOnPatternChosen(pattern -> {
            this.viewModel.beginPlacing(pattern);
            this.worldView.requestFocus();
        });
        keepTextKeys(this.libraryView.getSearchField());
    }

    private void showLibrary(final boolean visible) {
        final var items = this.splitPane.getItems();
        if (visible && !items.contains(this.libraryView)) {
            items.addFirst(this.libraryView);
            this.splitPane.setDividerPositions(this.dividerPosition);
        } else if (!visible && items.contains(this.libraryView)) {
            this.dividerPosition = this.splitPane.getDividerPositions()[0];
            items.remove(this.libraryView);
        }
    }

    private void initializePlacing() {
        this.viewModel.placingProperty().subscribe(_ -> showHint());
        this.viewModel.ruleProperty().subscribe(_ -> showHint());
        this.rootPane.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && this.viewModel.placingProperty().get() != null) {
                this.viewModel.cancelPlacing();
                event.consume();
            }
        });
    }

    private void showHint() {
        final var pattern = this.viewModel.placingProperty().get();
        if (pattern == null) {
            this.hintLabel.setText("");
        } else if (pattern.rule().equals(this.viewModel.ruleProperty().get())) {
            this.hintLabel.setText(Messages.format("status.placing"));
        } else {
            this.hintLabel.setText(Messages.format("status.placingOtherRule", pattern.rule()));
        }
    }

    private void initializeRule() {
        this.ruleField.setConverter(new RuleConverter());
        this.ruleField.getItems().setAll(RuleConverter.knownRules());
        this.viewModel.ruleProperty().subscribe(this.ruleField::setValue);
        this.ruleField.valueProperty().subscribe(rule -> {
            if (rule == null) {
                // the input was not valid: show the rule that is still in use
                Platform.runLater(() -> this.ruleField.setValue(this.viewModel.ruleProperty().get()));
            } else if (!rule.equals(this.viewModel.ruleProperty().get())) {
                this.viewModel.changeRule(rule);
            }
        });
        this.ruleField.getEditor().textProperty().subscribe(text ->
                this.ruleField.pseudoClassStateChanged(INVALID, RuleConverter.parse(text).isEmpty()));
        keepTextKeys(this.ruleField);
    }

    /// Keeps the keys a text field needs away from the menu. Typing does not depend on these events.
    private static void keepTextKeys(final Control field) {
        field.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (TEXT_KEYS.contains(event.getCode()) && !event.isShortcutDown() && !event.isAltDown()) {
                event.consume();
            }
        });
    }

    @FXML
    private void handleNew() {
        if (confirmUnsavedChanges()) {
            this.viewModel.clear();
        }
    }

    @FXML
    private void handleOpen() {
        if (!confirmUnsavedChanges()) {
            return;
        }
        final var file = this.dialogs.chooseFileToOpen(this.folder);
        if (file == null) {
            return;
        }
        this.folder = file.toAbsolutePath().getParent();
        try {
            // unlike readString, this accepts comments in another encoding
            final var text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            this.viewModel.open(RleReader.read(text), file);
        } catch (final IOException e) {
            this.dialogs.showError(Messages.format("file.openFailed", file.getFileName(), describe(e)));
        } catch (final RleException e) {
            this.dialogs.showError(Messages.format("file.invalid", file.getFileName(), describe(e)));
        }
    }

    @FXML
    private void handleSave() {
        save(this.viewModel.fileProperty().get());
    }

    @FXML
    private void handleSaveAs() {
        save(null);
    }

    /// Saves the world.
    ///
    /// @param target the file, or `null` to ask for it
    /// @return `true` if the world was saved
    private boolean save(final Path target) {
        // the simulation may go on while the dialog is open: save what was visible before
        final var pattern = this.viewModel.toPattern();
        final var file = target != null ? target : chooseTarget();
        if (file == null) {
            return false;
        }
        try {
            Files.writeString(file, RleWriter.write(pattern));
        } catch (final IOException e) {
            this.dialogs.showError(Messages.format("file.saveFailed", file.getFileName(), describe(e)));
            return false;
        }
        this.viewModel.markSaved(file);
        return true;
    }

    private Path chooseTarget() {
        final var chosen = this.dialogs.chooseFileToSave(this.folder);
        if (chosen == null) {
            return null;
        }
        this.folder = chosen.toAbsolutePath().getParent();
        // not every system adds the extension; a file that would be overwritten without a question is left alone
        final var extended = chosen.resolveSibling(chosen.getFileName() + FILE_EXTENSION);
        return chosen.getFileName().toString().contains(".") || Files.exists(extended) ? chosen : extended;
    }

    @FXML
    private void handleCopy() {
        final var content = new ClipboardContent();
        content.putString(RleWriter.write(this.viewModel.toPattern()));
        Clipboard.getSystemClipboard().setContent(content);
    }

    @FXML
    private void handlePaste() {
        final var text = Clipboard.getSystemClipboard().getString();
        if (text == null || text.isBlank()) {
            this.dialogs.showError(Messages.format("clipboard.empty"));
            return;
        }
        try {
            this.viewModel.beginPlacing(RleReader.read(text));
        } catch (final RleException e) {
            this.dialogs.showError(Messages.format("clipboard.invalid", describe(e)));
        }
    }

    @FXML
    private void handleRandomFill() {
        if (confirmUnsavedChanges()) {
            this.dialogs.askForDensity(this.density).ifPresent(percent -> {
                this.density = percent;
                this.viewModel.fillRandomly(percent / 100.0, new Random());
            });
        }
    }

    private static String describe(final IOException exception) {
        // the message is often just the file name
        return exception.getClass().getSimpleName() + ", " + exception.getLocalizedMessage();
    }

    private static String describe(final RleException exception) {
        return Messages.format("rle." + exception.getProblem().name(), exception.getLine());
    }

    @FXML
    private void handleExit() {
        if (confirmUnsavedChanges()) {
            Platform.exit();
        }
    }

    @FXML
    private void handleFit() {
        this.viewModel.fitView();
    }

    @FXML
    private void handleRun() {
        this.viewModel.toggleRunning();
    }

    @FXML
    private void handleStep() {
        this.viewModel.step();
    }

    @FXML
    private void handleReset() {
        this.viewModel.reset();
    }
}
