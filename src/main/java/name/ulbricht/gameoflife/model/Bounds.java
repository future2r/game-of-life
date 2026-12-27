package name.ulbricht.gameoflife.model;

/// The smallest rectangle that contains a set of cells; all four limits belong to it.
///
/// @param minX the leftmost column
/// @param minY the topmost row
/// @param maxX the rightmost column
/// @param maxY the bottommost row
public record Bounds(int minX, int minY, int maxX, int maxY) {

    /// Checks the order of the limits.
    public Bounds {
        if (minX > maxX || minY > maxY) {
            throw new IllegalArgumentException(
                    "The minimum exceeds the maximum: " + minX + ", " + minY + ", " + maxX + ", " + maxY);
        }
    }

    /// Returns the number of columns.
    ///
    /// @return the width in cells, at least 1
    public int width() {
        return this.maxX - this.minX + 1;
    }

    /// Returns the number of rows.
    ///
    /// @return the height in cells, at least 1
    public int height() {
        return this.maxY - this.minY + 1;
    }

    /// Tells whether a cell lies within the limits.
    ///
    /// @param cell the cell to look up
    /// @return `true` if the cell belongs to the rectangle
    public boolean contains(final Cell cell) {
        return cell.x() >= this.minX && cell.x() <= this.maxX && cell.y() >= this.minY && cell.y() <= this.maxY;
    }
}
