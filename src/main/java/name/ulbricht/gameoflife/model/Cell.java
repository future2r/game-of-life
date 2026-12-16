package name.ulbricht.gameoflife.model;

import java.util.ArrayList;
import java.util.List;

/// The position of a cell in the unbounded world.
///
/// @param x the column, growing to the right
/// @param y the row, growing downwards
public record Cell(int x, int y) {

    /// Returns the cell at a distance from this one.
    ///
    /// @param dx the number of columns to the right, negative to the left
    /// @param dy the number of rows down, negative for up
    /// @return the cell at that position
    public Cell translate(final int dx, final int dy) {
        return new Cell(this.x + dx, this.y + dy);
    }

    /// Returns the cells on the straight line from this cell to another one, without gaps.
    ///
    /// @param end the last cell of the line
    /// @return the cells in order, including this one and the last one
    public List<Cell> lineTo(final Cell end) {
        final var width = end.x - this.x;
        final var height = end.y - this.y;
        final var steps = Math.max(Math.abs(width), Math.abs(height));
        final var line = new ArrayList<Cell>(steps + 1);
        line.add(this);
        for (var step = 1; step <= steps; step++) {
            final var progress = (double) step / steps;
            line.add(translate((int) Math.round(width * progress), (int) Math.round(height * progress)));
        }
        return line;
    }
}
