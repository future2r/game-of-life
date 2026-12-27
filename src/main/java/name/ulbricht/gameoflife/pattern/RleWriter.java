package name.ulbricht.gameoflife.pattern;

import java.util.Comparator;
import java.util.List;

import name.ulbricht.gameoflife.model.Cell;

/// Writes patterns in the RLE format; [RleReader] describes it.
public final class RleWriter {

    /// The format allows no longer lines for the cells.
    private static final int MAX_LINE_LENGTH = 70;

    private final StringBuilder text = new StringBuilder();
    private int lineLength;

    private RleWriter() {
    }

    /// Writes a pattern.
    ///
    /// @param pattern the pattern; its position in the world is not kept
    /// @return the content of an RLE file
    public static String write(final Pattern pattern) {
        return new RleWriter().writePattern(pattern);
    }

    private String writePattern(final Pattern pattern) {
        if (!pattern.name().isBlank()) {
            this.text.append("#N ").append(pattern.name().strip()).append('\n');
        }
        pattern.comments().forEach(comment -> this.text.append(comment).append('\n'));

        final var bounds = pattern.cells().bounds();
        this.text.append("x = ").append(bounds.map(area -> area.width()).orElse(0))
                .append(", y = ").append(bounds.map(area -> area.height()).orElse(0))
                .append(", rule = ").append(pattern.rule()).append('\n');
        bounds.ifPresent(area -> writeCells(pattern, area.minX(), area.minY()));
        writeRun(1, '!');
        return this.text.append('\n').toString();
    }

    private void writeCells(final Pattern pattern, final int left, final int top) {
        final var cells = pattern.cells().cells().stream()
                .sorted(Comparator.comparingInt(Cell::y).thenComparingInt(Cell::x)).toList();
        var x = left;
        var y = top;
        var index = 0;
        while (index < cells.size()) {
            final var first = cells.get(index);
            if (first.y() > y) {
                writeRun(first.y() - y, '$');
                y = first.y();
                x = left;
            }
            if (first.x() > x) {
                writeRun(first.x() - x, 'b');
            }
            final var length = countAdjacent(cells, index);
            writeRun(length, 'o');
            x = first.x() + length;
            index += length;
        }
    }

    /// Returns how many cells lie side by side from a position in the sorted list on.
    private static int countAdjacent(final List<Cell> cells, final int index) {
        final var first = cells.get(index);
        var length = 1;
        while (index + length < cells.size() && cells.get(index + length).equals(first.translate(length, 0))) {
            length++;
        }
        return length;
    }

    private void writeRun(final int length, final char tag) {
        final var run = length == 1 ? String.valueOf(tag) : length + String.valueOf(tag);
        if (this.lineLength + run.length() > MAX_LINE_LENGTH) {
            this.text.append('\n');
            this.lineLength = 0;
        }
        this.text.append(run);
        this.lineLength += run.length();
    }
}
