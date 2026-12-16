package name.ulbricht.gameoflife;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.Set;

import org.junit.jupiter.api.Test;

import name.ulbricht.gameoflife.pattern.PatternLibrary;
import name.ulbricht.gameoflife.pattern.RleException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesTest {

    private static final String BUNDLE = "name.ulbricht.gameoflife.i18n.messages";

    @Test
    void everyPatternAndCategoryHasAName() {
        for (final var category : PatternLibrary.Category.values()) {
            assertDefined("library." + category.name());
            category.ids().forEach(id -> assertDefined("library." + id));
        }
    }

    @Test
    void germanTextsAreComplete() {
        final var english = ResourceBundle.getBundle(BUNDLE, Locale.ROOT);
        final var german = ResourceBundle.getBundle(BUNDLE, Locale.GERMAN);

        assertEquals(Locale.GERMAN, german.getLocale());
        // a bundle includes the keys of its parent: compare the files
        assertEquals(keysOf("messages.properties"), keysOf("messages_de.properties"));
        for (final var key : english.keySet()) {
            assertEquals(new MessageFormat(english.getString(key)).getFormatsByArgumentIndex().length,
                    new MessageFormat(german.getString(key)).getFormatsByArgumentIndex().length, key);
        }
    }

    @Test
    void everyRleProblemHasAMessage() {
        Arrays.stream(RleException.Problem.values()).forEach(problem -> assertDefined("rle." + problem.name()));
    }

    private static Set<Object> keysOf(final String file) {
        final var properties = new Properties();
        try (var input = Messages.class.getResourceAsStream("i18n/" + file)) {
            properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties.keySet();
    }

    private static void assertDefined(final String key) {
        assertTrue(Messages.getBundle().containsKey(key), key);
    }
}
