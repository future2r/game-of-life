package name.ulbricht.gameoflife.view;

import name.ulbricht.gameoflife.model.Bounds;
import name.ulbricht.gameoflife.model.Cell;

/// The visible part of the world. It converts between positions on the screen and positions in the world.
///
/// World positions are measured in cells: the cell (x, y) covers the square from (x, y) to (x + 1, y + 1).
/// Screen positions are measured in pixels from the upper left corner of the view.
///
/// @param centerX  the world position in the center of the view, horizontally
/// @param centerY  the world position in the center of the view, vertically
/// @param cellSize the width and height of a cell in pixels; limited to the allowed range
/// @param width    the width of the view in pixels
/// @param height   the height of the view in pixels
public record Viewport(double centerX, double centerY, double cellSize, double width, double height) {

    /// The smallest size of a cell in pixels.
    public static final double MIN_CELL_SIZE = 1;

    /// The largest size of a cell in pixels.
    public static final double MAX_CELL_SIZE = 40;

    /// A view of the cells around (0, 0) that has no size yet.
    public static final Viewport INITIAL = new Viewport(0.5, 0.5, 12, 0, 0);

    /// Number of empty cells between a fitted world and the edge of the view.
    private static final int FIT_MARGIN = 2;

    /// Limits the size of a cell to the allowed range.
    public Viewport {
        cellSize = Math.clamp(cellSize, MIN_CELL_SIZE, MAX_CELL_SIZE);
    }

    /// Returns the cell at a screen position.
    ///
    /// @param screenX the horizontal position in pixels
    /// @param screenY the vertical position in pixels
    /// @return the cell that is drawn there
    public Cell toCell(final double screenX, final double screenY) {
        return new Cell((int) Math.floor(toWorldX(screenX)), (int) Math.floor(toWorldY(screenY)));
    }

    /// Returns the screen position of a column.
    ///
    /// @param x the column
    /// @return the position of its left edge in pixels
    public double toScreenX(final int x) {
        return (x - this.centerX) * this.cellSize + this.width / 2;
    }

    /// Returns the screen position of a row.
    ///
    /// @param y the row
    /// @return the position of its upper edge in pixels
    public double toScreenY(final int y) {
        return (y - this.centerY) * this.cellSize + this.height / 2;
    }

    /// Returns a view of another size with the same center.
    ///
    /// @param newWidth  the new width in pixels
    /// @param newHeight the new height in pixels
    /// @return the changed view
    public Viewport resized(final double newWidth, final double newHeight) {
        return new Viewport(this.centerX, this.centerY, this.cellSize, newWidth, newHeight);
    }

    /// Returns the view after its content was dragged.
    ///
    /// @param deltaX the distance in pixels the content moved to the right
    /// @param deltaY the distance in pixels the content moved down
    /// @return the changed view
    public Viewport dragged(final double deltaX, final double deltaY) {
        return new Viewport(this.centerX - deltaX / this.cellSize, this.centerY - deltaY / this.cellSize,
                this.cellSize, this.width, this.height);
    }

    /// Returns the view with another cell size and the same center.
    ///
    /// @param newCellSize the new size of a cell in pixels
    /// @return the changed view
    public Viewport zoomed(final double newCellSize) {
        return new Viewport(this.centerX, this.centerY, newCellSize, this.width, this.height);
    }

    /// Returns the view with another cell size; the world position under an anchor stays where it is.
    ///
    /// @param newCellSize the new size of a cell in pixels
    /// @param anchorX     the horizontal screen position of the anchor
    /// @param anchorY     the vertical screen position of the anchor
    /// @return the changed view
    public Viewport zoomed(final double newCellSize, final double anchorX, final double anchorY) {
        final var zoomed = zoomed(newCellSize);
        return new Viewport(
                this.centerX + toWorldX(anchorX) - zoomed.toWorldX(anchorX),
                this.centerY + toWorldY(anchorY) - zoomed.toWorldY(anchorY),
                zoomed.cellSize, this.width, this.height);
    }

    /// Returns a view that shows an area of the world as large as possible, with a small margin.
    ///
    /// @param bounds the area to show
    /// @return the changed view; a very large area is only centered, as the cell size has a lower limit
    public Viewport fitted(final Bounds bounds) {
        final var fittingSize = Math.min(this.width / (bounds.width() + 2.0 * FIT_MARGIN),
                this.height / (bounds.height() + 2.0 * FIT_MARGIN));
        return new Viewport(bounds.minX() + bounds.width() / 2.0, bounds.minY() + bounds.height() / 2.0,
                fittingSize, this.width, this.height);
    }

    /// Returns the cells that are at least partly visible.
    ///
    /// @return the area from the upper left to the lower right corner of the view
    public Bounds visibleCells() {
        final var first = toCell(0, 0);
        final var last = toCell(this.width, this.height);
        return new Bounds(first.x(), first.y(), last.x(), last.y());
    }

    private double toWorldX(final double screenX) {
        return this.centerX + (screenX - this.width / 2) / this.cellSize;
    }

    private double toWorldY(final double screenY) {
        return this.centerY + (screenY - this.height / 2) / this.cellSize;
    }
}
