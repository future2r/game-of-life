package name.ulbricht.gameoflife.pattern;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.pattern.RleException.Problem;

/// Reads patterns in the RLE format (run length encoded), the common exchange format for such patterns.
///
/// Comment lines start with `#`. A header names the size and the rule. The cells follow as runs of dead (`b`)
/// and living (`o`) cells and ends of rows (`$`), each with an optional count in front, up to an exclamation
/// mark. The size in the header is not evaluated. The header or its rule may be missing; the rule then comes from a
/// `#r` line, which older files have, or is Conway's.
public final class RleReader {

    /// The number of living cells a pattern may have at most. It protects against damaged files.
    public static final int MAX_POPULATION = 1_000_000;

    /// The number of columns and of rows a pattern may have at most.
    public static final int MAX_EXTENT = 100_000_000;

    /// The number of bytes a file may have at most. Larger ones would not fit into the memory.
    public static final long MAX_FILE_SIZE = 100_000_000;

    private static final java.util.regex.Pattern HEADER = java.util.regex.Pattern.compile(
            "x\\s*=\\s*\\d+\\s*,\\s*y\\s*=\\s*\\d+\\s*(?:,\\s*rule\\s*=\\s*(\\S+)\\s*)?",
            java.util.regex.Pattern.CASE_INSENSITIVE);

    /// The older notation without letters, survival first.
    private static final java.util.regex.Pattern SURVIVAL_FIRST = java.util.regex.Pattern.compile(
            "([0-8]*)/([0-8]*)");

    private static final String NAME_PREFIX = "#N";
    private static final String RULE_PREFIX = "#r";

    /// A comment, but not the extended header of some programs, which looks like one and holds a position.
    private static final java.util.regex.Pattern COMMENT = java.util.regex.Pattern.compile("#[COc](?!XRLE).*",
            java.util.regex.Pattern.DOTALL);

    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final List<String> lines;
    private final List<String> comments = new ArrayList<>();
    private final List<Cell> cells = new ArrayList<>();
    private String name = "";
    /// The rule of the header, or `null`.
    private Rule rule;

    /// The text and the number of the `#r` line, or `null`.
    private String oldRule;
    private int oldRuleLine;

    /// The position of the next cell.
    private int x;
    private int y;

    /// The count in front of the next tag, or 0 if none was read yet.
    private int count;

    private RleReader(final String text) {
        this.lines = (text.startsWith(BYTE_ORDER_MARK) ? text.substring(1) : text).lines().toList();
    }

    /// Reads a pattern.
    ///
    /// @param text the content of an RLE file
    /// @return the pattern; its upper left corner is the cell (0, 0)
    /// @throws RleException if the text is not in the RLE format
    public static Pattern read(final String text) throws RleException {
        return new RleReader(text).read();
    }

    /// Reads a pattern from the content of a file. It is UTF-8 or, as in many older files, ISO-8859-1.
    ///
    /// @param content the content of an RLE file
    /// @return the pattern; its upper left corner is the cell (0, 0)
    /// @throws RleException if the content is not in the RLE format
    public static Pattern read(final byte[] content) throws RleException {
        return read(decode(content));
    }

    /// Tells whether a world is small enough to be read again after it was written.
    ///
    /// @param world the world
    /// @return `true` if it keeps all limits
    public static boolean isReadable(final Generation world) {
        return world.population() <= MAX_POPULATION && world.bounds()
                .map(bounds -> bounds.width() <= MAX_EXTENT && bounds.height() <= MAX_EXTENT).orElse(true);
    }

    private static String decode(final byte[] content) {
        try {
            // unlike the constructor of String, a new decoder reports what is not UTF-8
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(content)).toString();
        } catch (CharacterCodingException _) {
            return new String(content, StandardCharsets.ISO_8859_1);
        }
    }

    private Pattern read() throws RleException {
        var cellsBegun = false;
        for (var index = 0; index < this.lines.size(); index++) {
            final var line = this.lines.get(index).strip();
            final var lineNumber = index + 1;
            if (line.startsWith("#")) {
                readComment(line, lineNumber);
            } else if (!cellsBegun && (line.startsWith("x") || line.startsWith("X"))) {
                readHeader(line, lineNumber);
                cellsBegun = true;
            } else if (!line.isEmpty()) {
                cellsBegun = true;
                if (readCells(line, lineNumber)) {
                    return new Pattern(this.name, this.comments, findRule(), Generation.of(this.cells));
                }
            }
        }
        throw new RleException(Problem.MISSING_END, Math.max(1, this.lines.size()));
    }

    private Rule findRule() throws RleException {
        if (this.rule != null) {
            return this.rule;
        }
        return this.oldRule == null ? Rule.CONWAY : readRule(this.oldRule, this.oldRuleLine);
    }

    private void readComment(final String line, final int lineNumber) {
        if (line.startsWith(NAME_PREFIX)) {
            this.name = line.substring(NAME_PREFIX.length()).strip();
        } else if (line.startsWith(RULE_PREFIX)) {
            this.oldRule = line.substring(RULE_PREFIX.length()).strip();
            this.oldRuleLine = lineNumber;
        } else if (COMMENT.matcher(line).matches()) {
            this.comments.add(line);
        }
        // other lines hold positions, which are not kept
    }

    private void readHeader(final String line, final int lineNumber) throws RleException {
        final var matcher = HEADER.matcher(line);
        if (!matcher.matches()) {
            throw new RleException(Problem.INVALID_HEADER, lineNumber);
        }
        if (matcher.group(1) != null) {
            this.rule = readRule(matcher.group(1), lineNumber);
        }
    }

    private static Rule readRule(final String notation, final int lineNumber) throws RleException {
        final var older = SURVIVAL_FIRST.matcher(notation);
        try {
            return Rule.parse(older.matches() ? "B" + older.group(2) + "/S" + older.group(1) : notation);
        } catch (IllegalArgumentException _) {
            throw new RleException(Problem.UNSUPPORTED_RULE, lineNumber);
        }
    }

    /// Reads a line of cells.
    ///
    /// @return `true` if the line contains the end of the pattern
    private boolean readCells(final String line, final int lineNumber) throws RleException {
        for (final var character : line.toCharArray()) {
            if (character == '!') {
                return true;
            }
            if (character >= '0' && character <= '9') {
                this.count = this.count * 10 + character - '0';
                requireSize(this.count <= MAX_EXTENT, lineNumber);
            } else if (!Character.isWhitespace(character)) {
                readRun(character, Math.max(1, this.count), lineNumber);
                this.count = 0;
            }
        }
        return false;
    }

    private void readRun(final char tag, final int length, final int lineNumber) throws RleException {
        switch (tag) {
            case 'b' -> this.x += length;
            case 'o' -> {
                requireSize(length <= MAX_POPULATION - this.cells.size(), lineNumber);
                for (var index = 0; index < length; index++) {
                    this.cells.add(new Cell(this.x + index, this.y));
                }
                this.x += length;
            }
            case '$' -> {
                this.x = 0;
                this.y += length;
            }
            default -> throw new RleException(Problem.INVALID_CHARACTER, lineNumber);
        }
        requireSize(this.x <= MAX_EXTENT && this.y <= MAX_EXTENT, lineNumber);
    }

    private static void requireSize(final boolean allowed, final int lineNumber) throws RleException {
        if (!allowed) {
            throw new RleException(Problem.TOO_LARGE, lineNumber);
        }
    }
}
