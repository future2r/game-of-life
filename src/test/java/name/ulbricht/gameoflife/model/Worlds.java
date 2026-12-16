package name.ulbricht.gameoflife.model;

import java.util.ArrayList;

/// Worlds used by several tests.
public final class Worlds {

    public static final Generation BLINKER = of("OOO");

    public static final Generation GLIDER = of("""
            .O.
            ..O
            OOO
            """);

    public static final Generation R_PENTOMINO = of("""
            .OO
            OO.
            .O.
            """);

    public static final Generation GOSPER_GLIDER_GUN = of("""
            ........................O...........
            ......................O.O...........
            ............OO......OO............OO
            ...........O...O....OO............OO
            OO........O.....O...OO..............
            OO........O...O.OO....O.O...........
            ..........O.....O.......O...........
            ...........O...O....................
            ............OO......................
            """);

    private Worlds() {
    }

    /// Reads a picture with `O` for a living cell; its upper left corner is the cell (0, 0).
    public static Generation of(final String picture) {
        final var cells = new ArrayList<Cell>();
        final var lines = picture.lines().toList();
        for (var y = 0; y < lines.size(); y++) {
            for (var x = 0; x < lines.get(y).length(); x++) {
                if (lines.get(y).charAt(x) == 'O') {
                    cells.add(new Cell(x, y));
                }
            }
        }
        return Generation.of(cells);
    }

    public static Generation translate(final Generation generation, final int dx, final int dy) {
        return Generation.of(generation.cells().stream().map(cell -> cell.translate(dx, dy)).toList());
    }

    public static Generation advance(final Generation generation, final int steps) {
        var result = generation;
        for (var step = 0; step < steps; step++) {
            result = result.next(Rule.CONWAY);
        }
        return result;
    }
}
