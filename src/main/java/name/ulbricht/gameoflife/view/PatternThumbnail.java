package name.ulbricht.gameoflife.view;

import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;

import name.ulbricht.gameoflife.model.Generation;

/// A small picture of a pattern. The style sheet sets its color as the background of `pattern-cells`.
final class PatternThumbnail extends StackPane {

    private static final double SIZE = 28;
    private static final double MAX_CELL_SIZE = 5;

    /// Creates the picture.
    ///
    /// @param cells the living cells, at least one
    PatternThumbnail(final Generation cells) {
        final var bounds = cells.bounds().orElseThrow();
        final var path = new StringBuilder();
        for (final var cell : cells.cells()) {
            path.append('M').append(cell.x()).append(' ').append(cell.y()).append("h1v1h-1z");
        }
        final var shape = new SVGPath();
        shape.setContent(path.toString());

        final var cellSize = Math.min(MAX_CELL_SIZE, SIZE / Math.max(bounds.width(), bounds.height()));
        final var picture = new Region();
        picture.getStyleClass().add("pattern-cells");
        picture.setShape(shape);
        fixSize(picture, bounds.width() * cellSize, bounds.height() * cellSize);

        fixSize(this, SIZE, SIZE);
        getChildren().add(picture);
    }

    private static void fixSize(final Region region, final double width, final double height) {
        region.setMinSize(width, height);
        region.setPrefSize(width, height);
        region.setMaxSize(width, height);
    }
}
