package name.ulbricht.gameoflife.view;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javafx.util.StringConverter;

import name.ulbricht.gameoflife.model.Rule;

/// Converts between rules and the text of the rule field: known rules show their name and the notation, others
/// only the notation.
final class RuleConverter extends StringConverter<Rule> {

    private static final Map<Rule, String> KNOWN_RULES = createKnownRules();

    /// Returns the rules with a name.
    ///
    /// @return the rules in the order in which they are offered
    static List<Rule> knownRules() {
        return List.copyOf(KNOWN_RULES.keySet());
    }

    /// Reads the text of the rule field: the name of a known rule, a notation or both as the field shows them.
    ///
    /// @param text the text
    /// @return the rule, or empty if the text is not a valid rule
    static Optional<Rule> parse(final String text) {
        final var input = text.strip();
        for (final var known : KNOWN_RULES.entrySet()) {
            if (input.equalsIgnoreCase(known.getValue()) || input.equalsIgnoreCase(describe(known.getKey()))) {
                return Optional.of(known.getKey());
            }
        }
        try {
            return Optional.of(Rule.parse(input));
        } catch (IllegalArgumentException _) {
            return Optional.empty();
        }
    }

    @Override
    public String toString(final Rule rule) {
        return rule == null ? "" : describe(rule);
    }

    @Override
    public Rule fromString(final String text) {
        return text == null ? null : parse(text).orElse(null);
    }

    private static String describe(final Rule rule) {
        final var name = KNOWN_RULES.get(rule);
        return name == null ? rule.toString() : name + " (" + rule + ")";
    }

    private static Map<Rule, String> createKnownRules() {
        final var rules = new LinkedHashMap<Rule, String>();
        rules.put(Rule.CONWAY, "Conway");
        rules.put(Rule.parse("B36/S23"), "HighLife");
        rules.put(Rule.parse("B3678/S34678"), "Day & Night");
        rules.put(Rule.parse("B2/S"), "Seeds");
        rules.put(Rule.parse("B3/S012345678"), "Life without Death");
        return rules;
    }
}
