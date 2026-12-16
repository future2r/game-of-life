package name.ulbricht.gameoflife.pattern;

import java.util.List;

import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;

import static java.util.Objects.requireNonNull;

/// Living cells together with what a pattern file says about them.
///
/// @param name     the name, or an empty text
/// @param comments the comment lines of the file as they are, each starting with `#`
/// @param rule     the rule the pattern is made for
/// @param cells    the living cells
public record Pattern(String name, List<String> comments, Rule rule, Generation cells) {

    /// Checks and copies the values.
    public Pattern {
        requireNonNull(name);
        comments = List.copyOf(comments);
        requireNonNull(rule);
        requireNonNull(cells);
    }

    /// Returns this pattern moved so that its center lies on a cell.
    ///
    /// @param x the column of the new center
    /// @param y the row of the new center
    /// @return the cells at their new position
    public Generation centeredAt(final int x, final int y) {
        return this.cells.bounds()
                .map(bounds -> this.cells.translate(
                        x - bounds.minX() - bounds.width() / 2, y - bounds.minY() - bounds.height() / 2))
                .orElse(this.cells);
    }
}
