package name.ulbricht.gameoflife.pattern;

import java.io.Serial;

/// Signals a text that is not a pattern in the RLE format.
public final class RleException extends Exception {

    @Serial
    private static final long serialVersionUID = 1L;

    /// What is wrong with the text.
    public enum Problem {

        /// The header line cannot be read.
        INVALID_HEADER,

        /// The rule of the header is not supported.
        UNSUPPORTED_RULE,

        /// The cells contain a character without meaning.
        INVALID_CHARACTER,

        /// The pattern has too many living cells or is too wide or too high.
        TOO_LARGE,

        /// The exclamation mark at the end of the cells is missing.
        MISSING_END
    }

    /// The problem.
    private final Problem problem;

    /// The number of the line, starting with 1.
    private final int line;

    /// Creates an exception.
    ///
    /// @param problem what is wrong
    /// @param line    the number of the line, starting with 1
    public RleException(final Problem problem, final int line) {
        super("Line " + line + ": " + problem);
        this.problem = problem;
        this.line = line;
    }

    /// Returns what is wrong with the text.
    ///
    /// @return the problem
    public Problem getProblem() {
        return this.problem;
    }

    /// Returns where the problem is.
    ///
    /// @return the number of the line, starting with 1
    public int getLine() {
        return this.line;
    }
}
