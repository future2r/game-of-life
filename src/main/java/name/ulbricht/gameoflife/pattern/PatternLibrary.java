package name.ulbricht.gameoflife.pattern;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/// The built-in patterns. All of them are made for Conway's rule.
public final class PatternLibrary {

    /// The kinds of patterns, in the order in which they are shown.
    public enum Category {

        /// Patterns that never change.
        STILL_LIFES("block", "beehive", "loaf", "boat", "tub", "pond", "eater"),

        /// Patterns that return to their first state in the same place.
        OSCILLATORS("blinker", "toad", "beacon", "clock", "pulsar", "figure-eight", "koks-galaxy",
                "pentadecathlon"),

        /// Patterns that return to their first state in another place.
        SPACESHIPS("glider", "lightweight-spaceship", "middleweight-spaceship", "heavyweight-spaceship",
                "copperhead"),

        /// Patterns that emit spaceships again and again.
        GUNS("gosper-glider-gun", "simkin-glider-gun"),

        /// Small patterns that take a long time to settle.
        METHUSELAHS("r-pentomino", "acorn", "diehard", "pi-heptomino", "thunderbird");

        private final List<String> ids;

        Category(final String... ids) {
            this.ids = List.of(ids);
        }

        /// Returns the identifiers of the patterns of this kind.
        ///
        /// @return the identifiers in the order in which they are shown
        public List<String> ids() {
            return this.ids;
        }
    }

    /// The identifier of the pattern shown at the start of the application.
    public static final String INITIAL_PATTERN = "gosper-glider-gun";

    private PatternLibrary() {
    }

    /// Loads a pattern.
    ///
    /// @param id the identifier of the pattern
    /// @return the pattern
    /// @throws IllegalArgumentException if there is no such pattern
    public static Pattern load(final String id) {
        try (var stream = PatternLibrary.class.getResourceAsStream("library/" + id + ".rle")) {
            if (stream == null) {
                throw new IllegalArgumentException("No such pattern: " + id);
            }
            return RleReader.read(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        } catch (final RleException e) {
            throw new IllegalStateException("Damaged pattern: " + id, e);
        }
    }
}
