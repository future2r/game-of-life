package name.ulbricht.gameoflife.model;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/// A life-like rule: it decides from the number of living neighbors whether a cell lives in the next
/// generation.
///
/// Birth without any neighbor (B0) is not allowed. In an unbounded world it would bring infinitely many
/// cells to life at once.
///
/// @param birth    the numbers of neighbors that bring a dead cell to life, each from 1 to 8
/// @param survival the numbers of neighbors that keep a living cell alive, each from 0 to 8
public record Rule(Set<Integer> birth, Set<Integer> survival) {

    /// The rule of Conway's Game of Life, B3/S23.
    public static final Rule CONWAY = new Rule(Set.of(3), Set.of(2, 3));

    private static final int MAX_NEIGHBORS = 8;
    private static final Pattern NOTATION = Pattern.compile("B([0-8]*)/S([0-8]*)");

    /// Checks and copies the numbers of neighbors.
    public Rule {
        birth = Set.copyOf(birth);
        survival = Set.copyOf(survival);
        if (birth.contains(0)) {
            throw new IllegalArgumentException("Birth without neighbors (B0) is not possible in an unbounded world");
        }
        requireNeighborCounts(birth);
        requireNeighborCounts(survival);
    }

    /// Reads a rule in B/S notation, such as `B3/S23`. Upper and lower case are equivalent.
    ///
    /// @param notation the rule in B/S notation
    /// @return the rule
    /// @throws IllegalArgumentException if the text is not in B/S notation or contains B0
    public static Rule parse(final String notation) {
        final var matcher = NOTATION.matcher(notation.strip().toUpperCase(Locale.ROOT));
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Not a rule in B/S notation: " + notation);
        }
        return new Rule(digits(matcher.group(1)), digits(matcher.group(2)));
    }

    /// Tells whether a dead cell comes to life.
    ///
    /// @param neighbors the number of its living neighbors
    /// @return `true` if the cell lives in the next generation
    public boolean isBorn(final int neighbors) {
        return this.birth.contains(neighbors);
    }

    /// Tells whether a living cell stays alive.
    ///
    /// @param neighbors the number of its living neighbors
    /// @return `true` if the cell lives in the next generation
    public boolean survives(final int neighbors) {
        return this.survival.contains(neighbors);
    }

    /// Returns the rule in B/S notation with ascending numbers; [#parse(String)] reads it.
    ///
    /// @return the notation, such as `B3/S23`
    @Override
    public String toString() {
        return "B" + join(this.birth) + "/S" + join(this.survival);
    }

    private static void requireNeighborCounts(final Set<Integer> counts) {
        for (final var count : counts) {
            if (count < 0 || count > MAX_NEIGHBORS) {
                throw new IllegalArgumentException("A cell cannot have " + count + " neighbors");
            }
        }
    }

    private static Set<Integer> digits(final String text) {
        return text.chars().mapToObj(digit -> digit - '0').collect(Collectors.toUnmodifiableSet());
    }

    private static String join(final Set<Integer> counts) {
        return counts.stream().sorted().map(String::valueOf).collect(Collectors.joining());
    }
}
