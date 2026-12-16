package name.ulbricht.gameoflife.model;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// The state of the world at one moment, as an immutable set of living cells.
///
/// The world has no edge: every cell that is not in the set is dead. The effort to compute the next
/// generation therefore depends on the number of living cells and not on the extent of the world.
public final class Generation {

    /// The world without any living cell.
    public static final Generation EMPTY = new Generation(new HashSet<>());

    private final Set<Cell> cells;

    /// Takes over the given set without copying it; the caller must not change it afterwards.
    private Generation(final Set<Cell> cells) {
        this.cells = Collections.unmodifiableSet(cells);
    }

    /// Creates a generation from its living cells.
    ///
    /// @param cells the living cells; they are copied
    /// @return the generation
    public static Generation of(final Collection<Cell> cells) {
        return new Generation(new HashSet<>(cells));
    }

    /// Returns the living cells.
    ///
    /// @return an unmodifiable set in no particular order
    public Set<Cell> cells() {
        return this.cells;
    }

    /// Returns the number of living cells.
    ///
    /// @return the population
    public int population() {
        return this.cells.size();
    }

    /// Tells whether a cell is alive.
    ///
    /// @param cell the cell to look up
    /// @return `true` if the cell is alive
    public boolean isAlive(final Cell cell) {
        return this.cells.contains(cell);
    }

    /// Returns the smallest rectangle that contains all living cells.
    ///
    /// @return the bounds, or empty if no cell is alive
    public Optional<Bounds> bounds() {
        if (this.cells.isEmpty()) {
            return Optional.empty();
        }
        var minX = Integer.MAX_VALUE;
        var minY = Integer.MAX_VALUE;
        var maxX = Integer.MIN_VALUE;
        var maxY = Integer.MIN_VALUE;
        for (final var cell : this.cells) {
            minX = Math.min(minX, cell.x());
            minY = Math.min(minY, cell.y());
            maxX = Math.max(maxX, cell.x());
            maxY = Math.max(maxY, cell.y());
        }
        return Optional.of(new Bounds(minX, minY, maxX, maxY));
    }

    /// Returns this generation with additional living cells.
    ///
    /// @param added the cells to bring to life; cells that are alive already stay alive
    /// @return the changed generation
    public Generation with(final Collection<Cell> added) {
        final var changed = new HashSet<>(this.cells);
        changed.addAll(added);
        return new Generation(changed);
    }

    /// Returns this generation without some of its living cells.
    ///
    /// @param removed the cells to kill; cells that are dead already stay dead
    /// @return the changed generation
    public Generation without(final Collection<Cell> removed) {
        final var changed = new HashSet<>(this.cells);
        removed.forEach(changed::remove);
        return new Generation(changed);
    }

    /// Returns this generation moved to another place.
    ///
    /// @param dx the number of columns to the right, negative to the left
    /// @param dy the number of rows down, negative for up
    /// @return the moved generation
    public Generation translate(final int dx, final int dy) {
        final var moved = new HashSet<Cell>();
        this.cells.forEach(cell -> moved.add(cell.translate(dx, dy)));
        return new Generation(moved);
    }

    /// Computes the generation that follows this one.
    ///
    /// @param rule the rule to apply
    /// @return the next generation
    public Generation next(final Rule rule) {
        final var neighbors = countNeighbors();
        final var next = new HashSet<Cell>();
        // a living cell without neighbors is missing in the map
        for (final var cell : this.cells) {
            if (rule.survives(neighbors.getOrDefault(cell, 0))) {
                next.add(cell);
            }
        }
        neighbors.forEach((cell, count) -> {
            if (rule.isBorn(count) && !this.cells.contains(cell)) {
                next.add(cell);
            }
        });
        return new Generation(next);
    }

    /// Counts the living neighbors of every cell that has at least one.
    private Map<Cell, Integer> countNeighbors() {
        final var neighbors = new HashMap<Cell, Integer>();
        for (final var cell : this.cells) {
            for (var dy = -1; dy <= 1; dy++) {
                for (var dx = -1; dx <= 1; dx++) {
                    if (dx != 0 || dy != 0) {
                        neighbors.merge(cell.translate(dx, dy), 1, Integer::sum);
                    }
                }
            }
        }
        return neighbors;
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof final Generation generation && this.cells.equals(generation.cells);
    }

    @Override
    public int hashCode() {
        return this.cells.hashCode();
    }

    @Override
    public String toString() {
        return "Generation[population=" + population() + "]";
    }
}
