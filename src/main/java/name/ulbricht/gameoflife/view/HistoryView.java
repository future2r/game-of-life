package name.ulbricht.gameoflife.view;

import java.util.List;

import javafx.css.CssMetaData;
import javafx.css.SimpleStyleableObjectProperty;
import javafx.css.Styleable;
import javafx.css.StyleableObjectProperty;
import javafx.css.StyleablePropertyFactory;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

import name.ulbricht.gameoflife.Messages;

/// Shows the population of the latest generations as a line.
///
/// The colors come from the style sheet: `-history-line-color` and `-history-text-color`.
public final class HistoryView extends Region {

    private static final StyleablePropertyFactory<HistoryView> STYLES =
            new StyleablePropertyFactory<>(Region.getClassCssMetaData());
    private static final CssMetaData<HistoryView, Color> LINE_COLOR =
            STYLES.createColorCssMetaData("-history-line-color", view -> view.lineColor, Color.BLACK);
    private static final CssMetaData<HistoryView, Color> TEXT_COLOR =
            STYLES.createColorCssMetaData("-history-text-color", view -> view.textColor, Color.GRAY);

    private static final double PADDING = 6;
    private static final double TEXT_HEIGHT = 16;

    /// A shorter history does not fill the width, so that the line grows visibly at the beginning.
    private static final int MIN_GENERATIONS = 200;

    private final Canvas canvas = new Canvas();
    private final StyleableObjectProperty<Color> lineColor =
            new SimpleStyleableObjectProperty<>(LINE_COLOR, this, "lineColor", Color.BLACK);
    private final StyleableObjectProperty<Color> textColor =
            new SimpleStyleableObjectProperty<>(TEXT_COLOR, this, "textColor", Color.GRAY);

    private MainViewModel viewModel;

    /// Creates a view without content; [#setViewModel(MainViewModel)] completes it.
    public HistoryView() {
        getStyleClass().add("history-view");
        getChildren().add(this.canvas);
    }

    /// Connects the view with the history it shows. Called once.
    ///
    /// @param viewModel the view model
    void setViewModel(final MainViewModel viewModel) {
        this.viewModel = viewModel;
        viewModel.snapshotProperty().subscribe(_ -> requestLayout());
        this.lineColor.subscribe(_ -> requestLayout());
        this.textColor.subscribe(_ -> requestLayout());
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
        graphics.clearRect(0, 0, getWidth(), getHeight());
        if (this.viewModel != null) {
            final var history = this.viewModel.getPopulationHistory();
            final var maximum = history.stream().mapToInt(Integer::intValue).max().orElse(0);
            drawMaximum(graphics, maximum);
            drawLine(graphics, history, maximum);
        }
    }

    private void drawMaximum(final GraphicsContext graphics, final int maximum) {
        graphics.setFill(this.textColor.get());
        graphics.setTextBaseline(VPos.TOP);
        graphics.fillText(Messages.format("history.maximum", maximum), PADDING, PADDING / 2);
    }

    private void drawLine(final GraphicsContext graphics, final List<Integer> history, final int maximum) {
        final var top = PADDING + TEXT_HEIGHT;
        final var height = getHeight() - top - PADDING;
        final var distance = (getWidth() - 2 * PADDING) / (Math.max(MIN_GENERATIONS, history.size()) - 1);
        if (height <= 0 || distance <= 0) {
            return;
        }
        graphics.setStroke(this.lineColor.get());
        graphics.setLineWidth(1.5);
        graphics.beginPath();
        for (var index = 0; index < history.size(); index++) {
            final var share = maximum == 0 ? 0 : (double) history.get(index) / maximum;
            final var x = PADDING + index * distance;
            final var y = top + height * (1 - share);
            if (index == 0) {
                graphics.moveTo(x, y);
            }
            graphics.lineTo(x, y);
        }
        graphics.stroke();
    }
}
