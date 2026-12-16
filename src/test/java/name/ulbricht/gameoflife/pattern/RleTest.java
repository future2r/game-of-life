package name.ulbricht.gameoflife.pattern;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import name.ulbricht.gameoflife.model.Bounds;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Worlds;
import name.ulbricht.gameoflife.pattern.RleException.Problem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RleTest {

    private static final Rule HIGH_LIFE = Rule.parse("B36/S23");

    @Test
    void readsAllPartsOfAFile() throws RleException {
        final var pattern = RleReader.read("""
                #N Glider
                #O Richard K. Guy
                #C The smallest spaceship
                #P 5 5
                x = 3, y = 3, rule = B36/S23
                bob$2bo$
                3o!
                Anything after the end is ignored.
                """);

        assertEquals(new Pattern("Glider", List.of("#O Richard K. Guy", "#C The smallest spaceship"), HIGH_LIFE,
                Worlds.GLIDER), pattern);
    }

    @Test
    void byteOrderMarkIsIgnored() throws RleException {
        final var pattern = RleReader.read("\uFEFF#N Glider\nbo$2bo$3o!".getBytes(StandardCharsets.UTF_8));

        assertEquals("Glider", pattern.name());
        assertEquals(Worlds.GLIDER, pattern.cells());
    }

    @Test
    void keepsEveryCommentButNoPositions() throws RleException {
        final var pattern = RleReader.read("#C\n#Chttps://example.org\n#CXRLE Pos=0,-5 Gen=7\n#P 1 2\no!");

        assertEquals(List.of("#C", "#Chttps://example.org"), pattern.comments());
    }

    @Test
    void keepsCommentsWithUnusualLineSeparators() throws RleException {
        // the byte 0x85 is an ellipsis in older Windows files
        final var pattern = RleReader.read("#C wait\u0085 more\no!".getBytes(StandardCharsets.ISO_8859_1));

        assertEquals(List.of("#C wait\u0085 more"), pattern.comments());
    }

    @Test
    void headerIsOptional() throws RleException {
        assertEquals(new Pattern("", List.of(), Rule.CONWAY, Worlds.GLIDER), RleReader.read("bo$2bo$3o!"));
    }

    @Test
    void ruleIsOptionalAndWindowsLineEndsAreAccepted() throws RleException {
        final var pattern = RleReader.read("x=3,y=3\r\nbo$2bo$\r\n3o!\r\n");

        assertEquals(Rule.CONWAY, pattern.rule());
        assertEquals(Worlds.GLIDER, pattern.cells());
    }

    @Test
    void readsTheOlderNotationOfRules() throws RleException {
        assertEquals(HIGH_LIFE, RleReader.read("x = 1, y = 1, rule = 23/36\no!").rule());
    }

    @Test
    void readsTheRuleLineOfOlderFiles() throws RleException {
        assertEquals(HIGH_LIFE, RleReader.read("#r 23/36\nx = 1, y = 1\no!").rule());
        assertEquals(HIGH_LIFE, RleReader.read("#r B36/S23\no!").rule());
        // the header is more precise
        assertEquals(Rule.CONWAY, RleReader.read("#r 23/9\nx = 1, y = 1, rule = B3/S23\no!").rule());
    }

    @Test
    void countMaySpanLinesAndEmptyRowsAreSkipped() throws RleException {
        assertEquals(Worlds.of("""
                ............O

                O
                """), RleReader.read("1\n2bo2$o!").cells());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x = 3 y = 3~o!                          | INVALID_HEADER    | 1",
        "#N Test~x = 1, y = 1, rule = B03/S23~o! | UNSUPPORTED_RULE  | 2",
        "x = 1, y = 1, rule = B3/S23:T9,9~o!     | UNSUPPORTED_RULE  | 1",
        "#N Test~#r 23/9~x = 1, y = 1~o!         | UNSUPPORTED_RULE  | 2",
        "x = 1, y = 1~o$~A!                      | INVALID_CHARACTER | 3",
        "Hello World                             | INVALID_CHARACTER | 1",
        "99999999999o!                           | TOO_LARGE         | 1",
        "600000o$~600000o!                       | TOO_LARGE         | 2",
        "90000000b90000000bo!                    | TOO_LARGE         | 1",
        "x = 1, y = 1~o                          | MISSING_END       | 2",
        "''                                      | MISSING_END       | 1"})
    void namesProblemAndLine(final String text, final Problem problem, final int line) {
        final var exception = assertThrows(RleException.class, () -> RleReader.read(text.replace('~', '\n')));

        assertEquals(problem, exception.getProblem());
        assertEquals(line, exception.getLine());
    }

    @Test
    void writesTheCommonForm() {
        final var moved = Worlds.GLIDER.translate(-50, 70);

        assertEquals("""
                #N Glider
                #C Comment
                x = 3, y = 3, rule = B3/S23
                bo$2bo$3o!
                """, RleWriter.write(new Pattern("Glider", List.of("#C Comment"), Rule.CONWAY, moved)));
    }

    @Test
    void writesAnEmptyWorld() throws RleException {
        final var text = RleWriter.write(new Pattern("", List.of(), Rule.CONWAY, Generation.EMPTY));

        assertEquals("x = 0, y = 0, rule = B3/S23\n!\n", text);
        assertEquals(Generation.EMPTY, RleReader.read(text).cells());
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3})
    void readsWhatItWrites(final long seed) throws RleException {
        final var world = RandomFill.create(new Bounds(0, 0, 99, 79), 0.3, new Random(seed))
                .with(Worlds.of("O").cells());
        final var pattern = new Pattern("Random", List.of(), HIGH_LIFE, world);
        final var text = RleWriter.write(pattern);

        assertTrue(text.lines().skip(2).allMatch(line -> line.length() <= 70));
        // the upper left corner of the bounds becomes (0, 0)
        final var bounds = world.bounds().orElseThrow();
        assertEquals(world.translate(-bounds.minX(), -bounds.minY()), RleReader.read(text).cells());
    }
}
