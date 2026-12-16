package name.ulbricht.gameoflife.model;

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
}
