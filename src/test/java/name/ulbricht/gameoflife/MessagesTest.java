package name.ulbricht.gameoflife;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import name.ulbricht.gameoflife.pattern.PatternLibrary;
import name.ulbricht.gameoflife.pattern.RleException;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesTest {

    @Test
    void everyPatternAndCategoryHasAName() {
        for (final var category : PatternLibrary.Category.values()) {
            assertDefined("library." + category.name());
            category.ids().forEach(id -> assertDefined("library." + id));
        }
    }

    @Test
    void everyRleProblemHasAMessage() {
        Arrays.stream(RleException.Problem.values()).forEach(problem -> assertDefined("rle." + problem.name()));
    }

    private static void assertDefined(final String key) {
        assertTrue(Messages.getBundle().containsKey(key), key);
    }
}
