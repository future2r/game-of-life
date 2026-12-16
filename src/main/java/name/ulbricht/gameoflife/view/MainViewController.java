package name.ulbricht.gameoflife.view;

import java.util.List;

import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Slider;
import javafx.scene.input.MouseEvent;

import name.ulbricht.gameoflife.Messages;

/// Connects the controls of the main window with the [MainViewModel].
public final class MainViewController {

    private static final PseudoClass RUNNING = PseudoClass.getPseudoClass("running");

    @FXML
    private MainViewModel viewModel;

    @FXML
    private CheckMenuItem gridMenuItem;
    @FXML
    private MenuItem runMenuItem;

    @FXML
    private Button newButton;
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
    private WorldView worldView;

    @FXML
    private Label generationLabel;
    @FXML
    private Label populationLabel;
    @FXML
    private Label extentLabel;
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
        for (final var control : List.of(this.newButton, this.runButton, this.stepButton, this.resetButton,
                this.speedSlider, this.fitButton, this.zoomSlider)) {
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

    @FXML
    private void handleNew() {
        this.viewModel.clear();
    }

    @FXML
    private void handleExit() {
        Platform.exit();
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
