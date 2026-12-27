package name.ulbricht.gameoflife.view;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javafx.animation.AnimationTimer;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.SplitPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;

import name.ulbricht.gameoflife.Messages;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.settings.Appearance;
import name.ulbricht.gameoflife.settings.Settings;
import name.ulbricht.gameoflife.settings.WindowState;

/// Connects the controls of the main window with the [MainViewModel].
public final class MainViewController {

    private static final PseudoClass RUNNING = PseudoClass.getPseudoClass("running");
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");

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
    private CheckMenuItem historyMenuItem;
    @FXML
    private CheckMenuItem gridMenuItem;
    @FXML
    private RadioMenuItem systemMenuItem;
    @FXML
    private RadioMenuItem lightMenuItem;
    @FXML
    private RadioMenuItem darkMenuItem;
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
    private ToggleButton historyButton;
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
    private SplitPane worldSplitPane;
    @FXML
    private WorldView worldView;
    @FXML
    private HistoryView historyView;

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

    private CollapsibleArea libraryArea;
    private CollapsibleArea historyArea;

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
        this.viewModel.connect(new WindowDialogs(this.worldView), TextClipboard.ofSystem());
        initializeLibrary();
        initializeHistory();
        initializeAppearance();
        initializePlacing();
        initializeRule();
        initializeSpeed();
        initializeZoom();
        keepFocusOnWorld();
        applySettings(Settings.DEFAULTS);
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
                this.libraryButton, this.historyButton, this.runButton, this.stepButton, this.resetButton,
                this.speedSlider, this.libraryView.getTree(), this.fitButton, this.zoomSlider)) {
            control.addEventFilter(MouseEvent.MOUSE_RELEASED,
                    _ -> Platform.runLater(this::focusWorld));
        }
        this.ruleField.setOnHidden(_ -> Platform.runLater(this::focusWorld));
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

    /// Takes over stored settings. The dividers get their exact position only if the view has its size already.
    ///
    /// @param settings the settings; the position of the window is not evaluated
    public void applySettings(final Settings settings) {
        this.libraryArea.setState(settings.library());
        this.historyArea.setState(settings.history());
        this.viewModel.applySettings(settings);
    }

    /// Returns the current settings to store them.
    ///
    /// @param window position and size of the window
    /// @return the settings
    public Settings getSettings(final WindowState window) {
        return this.viewModel.getSettings(window, this.libraryArea.getState(), this.historyArea.getState());
    }

    /// Gives the keys to the world.
    public void focusWorld() {
        this.worldView.requestFocus();
    }

    /// Returns the view model.
    ///
    /// @return the state and the commands of the window
    public MainViewModel getViewModel() {
        return this.viewModel;
    }

    private void initializeLibrary() {
        this.libraryMenuItem.selectedProperty().bindBidirectional(this.viewModel.libraryVisibleProperty());
        this.libraryButton.selectedProperty().bindBidirectional(this.viewModel.libraryVisibleProperty());
        // before the area is removed, as the focus would move on to the first button
        this.viewModel.libraryVisibleProperty().subscribe(visible -> {
            if (!visible && this.libraryView.isFocusWithin()) {
                focusWorld();
            }
        });
        this.libraryArea = new CollapsibleArea(this.splitPane, this.libraryView,
                this.viewModel.libraryVisibleProperty());
        this.libraryView.setOnPatternChosen(pattern -> {
            this.viewModel.beginPlacing(pattern);
            this.worldView.requestFocus();
        });
        keepTextKeys(this.libraryView.getSearchField());
    }

    private void initializeHistory() {
        this.historyView.setViewModel(this.viewModel);
        this.historyMenuItem.selectedProperty().bindBidirectional(this.viewModel.historyVisibleProperty());
        this.historyButton.selectedProperty().bindBidirectional(this.viewModel.historyVisibleProperty());
        this.historyArea = new CollapsibleArea(this.worldSplitPane, this.historyView,
                this.viewModel.historyVisibleProperty());
    }

    private void initializeAppearance() {
        final var items = Map.of(Appearance.SYSTEM, this.systemMenuItem, Appearance.LIGHT, this.lightMenuItem,
                Appearance.DARK, this.darkMenuItem);
        items.forEach((appearance, item) ->
                item.setOnAction(_ -> this.viewModel.appearanceProperty().set(appearance)));
        this.viewModel.appearanceProperty().subscribe(appearance -> {
            items.get(appearance).setSelected(true);
            showAppearance();
        });
        this.rootPane.sceneProperty().subscribe(scene -> {
            if (scene != null) {
                // the style sheet belongs to the scene, so that the dialogs take it over
                scene.getStylesheets().add(MainView.getStylesheet());
                showAppearance();
            }
        });
    }

    private void showAppearance() {
        final var scene = this.rootPane.getScene();
        if (scene != null) {
            scene.getPreferences().setColorScheme(switch (this.viewModel.appearanceProperty().get()) {
                case SYSTEM -> null;
                case LIGHT -> ColorScheme.LIGHT;
                case DARK -> ColorScheme.DARK;
            });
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
        this.ruleField.valueProperty().subscribe(this::handleRuleValue);
        confirmRuleChosenFromList();
        confirmTypedRule();
        this.ruleField.getEditor().textProperty().subscribe(text ->
                this.ruleField.pseudoClassStateChanged(INVALID, RuleConverter.parse(text).isEmpty()));
        keepTextKeys(this.ruleField);
    }

    private void handleRuleValue(final Rule rule) {
        if (rule == null) {
            // the input was not valid: show the rule that is still in use
            Platform.runLater(() -> this.ruleField.setValue(this.viewModel.ruleProperty().get()));
        } else if (!rule.equals(this.viewModel.ruleProperty().get())) {
            this.viewModel.changeRule(rule);
        }
    }

    private void confirmRuleChosenFromList() {
        // the list exists only after the skin was created
        this.ruleField.skinProperty().subscribe(skin -> {
            if (skin instanceof final ComboBoxListViewSkin<?> listSkin) {
                final var list = listSkin.getPopupContent();
                list.addEventFilter(MouseEvent.MOUSE_RELEASED, _ -> confirmRule(this.ruleField.getValue()));
                list.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                    if (event.getCode() == KeyCode.ENTER) {
                        confirmRule(this.ruleField.getValue());
                    }
                });
            }
        });
    }

    private void confirmTypedRule() {
        this.ruleField.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                RuleConverter.parse(this.ruleField.getEditor().getText()).ifPresent(this::confirmRule);
            }
        });
        this.ruleField.focusedProperty().subscribe(focused -> {
            final var text = this.ruleField.getEditor().getText();
            // just passing the field is no choice
            if (!focused && !text.equals(this.ruleField.getConverter().toString(this.ruleField.getValue()))) {
                RuleConverter.parse(text).ifPresent(this::confirmRule);
            }
        });
    }

    /// Takes the rule in use as the choice of the user. The rule field reports only a rule that differs from it.
    private void confirmRule(final Rule rule) {
        if (this.viewModel.ruleProperty().get().equals(rule)) {
            this.viewModel.changeRule(rule);
            this.ruleField.getEditor().setText(this.ruleField.getConverter().toString(rule));
        }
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
        this.viewModel.newWorld();
    }

    @FXML
    private void handleOpen() {
        this.viewModel.openFile();
    }

    @FXML
    private void handleSave() {
        this.viewModel.save();
    }

    @FXML
    private void handleSaveAs() {
        this.viewModel.saveAs();
    }

    @FXML
    private void handleCopy() {
        this.viewModel.copy();
    }

    @FXML
    private void handlePaste() {
        this.viewModel.paste();
    }

    @FXML
    private void handleRandomFill() {
        this.viewModel.fillRandomly();
    }

    @FXML
    private void handleAbout() {
        this.viewModel.showAbout();
    }

    @FXML
    private void handleExit() {
        if (this.viewModel.confirmUnsavedChanges()) {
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
