package name.ulbricht.gameoflife.pattern;

import java.util.ArrayList;
import java.util.random.RandomGenerator;

import name.ulbricht.gameoflife.model.Bounds;
import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;

/// Creates random worlds.
public final class RandomFill {

    /// The number of living cells a random world has at most on average.
    public static final int MAX_POPULATION = 10_000;

    private RandomFill() {
    }

    /// Fills an area with random cells. If the area is too large for the density, only its middle is filled.
    ///
    /// @param area    the area to fill
    /// @param density the share of living cells, greater than 0 and at most 1
    /// @param random  the source of random numbers
    /// @return the random world
    public static Generation create(final Bounds area, final double density, final RandomGenerator random) {
        if (!(density > 0 && density <= 1)) {
            throw new IllegalArgumentException("Not a density: " + density);
        }
        final var limited = limit(area, MAX_POPULATION / density);
        final var cells = new ArrayList<Cell>();
        for (var y = limited.minY(); y <= limited.maxY(); y++) {
            for (var x = limited.minX(); x <= limited.maxX(); x++) {
                if (random.nextDouble() < density) {
                    cells.add(new Cell(x, y));
                }
            }
        }
        return Generation.of(cells);
    }

    /// Returns the middle of an area with the same proportions and at most the given number of cells.
    private static Bounds limit(final Bounds area, final double maxCells) {
        final var scale = Math.sqrt(maxCells / area.width() / area.height());
        if (scale >= 1) {
            return area;
        }
        final var width = Math.max(1, (int) (area.width() * scale));
        final var height = Math.max(1, (int) (area.height() * scale));
        final var left = area.minX() + (area.width() - width) / 2;
        final var top = area.minY() + (area.height() - height) / 2;
        return new Bounds(left, top, left + width - 1, top + height - 1);
    }
}
