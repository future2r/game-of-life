package name.ulbricht.gameoflife.view;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import javafx.geometry.Point2D;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Rule;
import name.ulbricht.gameoflife.model.Worlds;
import name.ulbricht.gameoflife.pattern.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainViewModelTest {

    private static final long SECOND = 1_000_000_000;

    private final FixedDialogs dialogs = new FixedDialogs();
    private final TextClipboard clipboard = createClipboard();
    private MainViewModel viewModel;

    @BeforeEach
    void createViewModel() {
        this.viewModel = new MainViewModel();
        this.viewModel.connect(this.dialogs, this.clipboard);
        this.viewModel.resizeView(400, 300);
        this.viewModel.edit(Worlds.GLIDER);
    }

    @Test
    void framesOnlyCountWhileRunning() {
        this.viewModel.handleFrame(0);
        assertShows(Worlds.GLIDER, 0);

        this.viewModel.toggleRunning();
        this.viewModel.handleFrame(SECOND);
        assertShows(Worlds.advance(Worlds.GLIDER, 1), 1);

        this.viewModel.toggleRunning();
        this.viewModel.handleFrame(3 * SECOND);
        assertShows(Worlds.advance(Worlds.GLIDER, 1), 1);
    }

    @Test
    void stepStopsTheSimulation() {
        this.viewModel.toggleRunning();
        this.viewModel.step();

        assertFalse(this.viewModel.isRunning());
        assertShows(Worlds.advance(Worlds.GLIDER, 1), 1);
    }

    @Test
    void resetStopsAndGoesBackToTheStart() {
        this.viewModel.step();
        this.viewModel.toggleRunning();
        this.viewModel.reset();

        assertFalse(this.viewModel.isRunning());
        assertShows(Worlds.GLIDER, 0);
    }

    @Test
    void clearStopsAndEmptiesTheWorld() {
        this.viewModel.toggleRunning();
        this.viewModel.clear();

        assertFalse(this.viewModel.isRunning());
        assertShows(Generation.EMPTY, 0);
    }

    @Test
    void strokeDrawsALineWithoutGaps() {
        this.viewModel.edit(Generation.EMPTY);
        this.viewModel.beginStroke(new Cell(0, 0));
        this.viewModel.continueStroke(new Cell(2, 0));
        this.viewModel.endStroke();
        this.viewModel.continueStroke(new Cell(9, 9));

        assertShows(Worlds.BLINKER, 0);
    }

    @Test
    void strokeFromALivingCellErases() {
        this.viewModel.edit(Worlds.BLINKER);
        this.viewModel.beginStroke(new Cell(2, 0));
        this.viewModel.continueStroke(new Cell(-5, 0));
        this.viewModel.endStroke();

        assertShows(Generation.EMPTY, 0);
    }

    @Test
    void drawnWorldIsTheNewStart() {
        this.viewModel.step();
        this.viewModel.beginStroke(new Cell(50, 50));
        this.viewModel.endStroke();
        final var drawn = this.viewModel.getSnapshot().generation();
        this.viewModel.step();
        this.viewModel.reset();

        assertShows(drawn, 0);
    }

    @Test
    void simulationWaitsForTheEndOfTheStroke() {
        this.viewModel.toggleRunning();
        this.viewModel.beginStroke(new Cell(50, 50));
        this.viewModel.handleFrame(SECOND);
        assertEquals(0, this.viewModel.getSnapshot().number());
        assertTrue(this.viewModel.isRunning());

        this.viewModel.endStroke();
        this.viewModel.handleFrame(2 * SECOND);
        assertEquals(1, this.viewModel.getSnapshot().number());
    }

    @Test
    void fitShowsTheWorldAndTheOriginIfItIsEmpty() {
        this.viewModel.edit(Worlds.translate(Worlds.GLIDER, 5_000, 5_000));
        this.viewModel.fitView();
        assertEquals(new Cell(5_001, 5_001), this.viewModel.getViewport().toCell(200, 150));

        this.viewModel.clear();
        assertEquals(new Cell(0, 0), this.viewModel.getViewport().toCell(200, 150));
    }

    @Test
    void placingAddsThePatternAroundThePointer() {
        final var pattern = new Pattern("", List.of(), Rule.parse("B36/S23"), Worlds.BLINKER);
        this.viewModel.edit(Generation.EMPTY);
        this.viewModel.beginPlacing(pattern);
        assertEquals(Optional.empty(), this.viewModel.getPreview());

        this.viewModel.pointerProperty().set(new Point2D(
                this.viewModel.getViewport().toScreenX(10) + 1, this.viewModel.getViewport().toScreenY(20) + 1));
        final var expected = Worlds.translate(Worlds.BLINKER, 9, 20);
        assertEquals(Optional.of(expected), this.viewModel.getPreview());
        assertShows(Generation.EMPTY, 0);

        this.viewModel.place(new Cell(10, 20));
        assertShows(expected, 0);
        assertEquals(Optional.empty(), this.viewModel.getPreview());
        assertEquals(Rule.CONWAY, this.viewModel.ruleProperty().get());
        assertTrue(this.viewModel.modifiedProperty().get());
    }

    @Test
    void openReplacesWorldAndRule() {
        final var file = Path.of("test.rle");
        final var pattern = new Pattern("Name", List.of("#C Comment"), Rule.parse("B36/S23"), Worlds.BLINKER);
        this.viewModel.toggleRunning();
        this.viewModel.beginStroke(new Cell(9, 9));
        this.viewModel.endStroke();
        this.viewModel.open(pattern, file);

        assertFalse(this.viewModel.isRunning());
        assertFalse(this.viewModel.modifiedProperty().get());
        assertEquals(file, this.viewModel.fileProperty().get());
        assertEquals(pattern.rule(), this.viewModel.ruleProperty().get());
        assertShows(Worlds.translate(Worlds.BLINKER, -1, 0), 0);
        assertEquals(pattern.name(), this.viewModel.toPattern().name());
        assertEquals(pattern.comments(), this.viewModel.toPattern().comments());

        this.viewModel.clear();
        assertEquals(null, this.viewModel.fileProperty().get());
        assertEquals("", this.viewModel.toPattern().name());
    }

    @Test
    void onlyDrawingAndPlacingModify(@TempDir final Path folder) {
        this.viewModel.step();
        this.viewModel.changeRule(Rule.parse("B36/S23"));
        this.viewModel.fillRandomly(0.3, new Random(1));
        assertFalse(this.viewModel.modifiedProperty().get());

        this.viewModel.beginStroke(new Cell(0, 0));
        this.viewModel.endStroke();
        assertTrue(this.viewModel.modifiedProperty().get());
        this.viewModel.step();
        assertTrue(this.viewModel.modifiedProperty().get());

        this.dialogs.setFile(folder.resolve("test.rle"));
        assertTrue(this.viewModel.save());
        assertFalse(this.viewModel.modifiedProperty().get());
    }

    @Test
    void randomFillStaysInTheVisibleArea() {
        this.viewModel.dragView(-5_000, 3_000);
        this.viewModel.fillRandomly(0.5, new Random(1));
        final var visible = this.viewModel.getViewport().visibleCells();
        final var filled = this.viewModel.getSnapshot().generation().bounds().orElseThrow();

        assertEquals(visible, filled);
    }

    @Test
    void savedLaterGenerationLeavesTheStartUnsaved(@TempDir final Path folder) {
        this.dialogs.setFile(folder.resolve("later.rle"));
        draw(new Cell(9, 9));
        this.viewModel.step();
        assertTrue(this.viewModel.save());
        assertFalse(this.viewModel.modifiedProperty().get());

        this.viewModel.reset();
        assertTrue(this.viewModel.modifiedProperty().get());
        assertTrue(this.viewModel.titleProperty().get().startsWith("*later.rle"));

        assertTrue(this.viewModel.save());
        this.viewModel.step();
        this.viewModel.reset();
        assertFalse(this.viewModel.modifiedProperty().get());
    }

    @Test
    void ruleChangeMakesTheSavedGenerationTheStart(@TempDir final Path folder) {
        this.dialogs.setFile(folder.resolve("later.rle"));
        draw(new Cell(9, 9));
        this.viewModel.step();
        this.viewModel.save();
        this.viewModel.changeRule(Rule.parse("B36/S23"));
        this.viewModel.step();
        this.viewModel.reset();

        assertFalse(this.viewModel.modifiedProperty().get());
    }

    @Test
    void dialogEndsTheStroke() {
        this.viewModel.beginStroke(new Cell(9, 9));
        this.viewModel.openFile();
        this.viewModel.toggleRunning();
        this.viewModel.handleFrame(SECOND);

        assertEquals(1, this.viewModel.getSnapshot().number());
    }

    @Test
    void newWorldEndsTheStroke() {
        this.viewModel.beginStroke(new Cell(9, 9));
        this.viewModel.clear();
        this.viewModel.continueStroke(new Cell(12, 9));

        assertShows(Generation.EMPTY, 0);
        assertFalse(this.viewModel.modifiedProperty().get());
    }

    @Test
    void savedFilesAlwaysHaveTheExtension(@TempDir final Path folder) throws IOException {
        this.dialogs.setFile(folder.resolve("Gun v1.2"));
        assertTrue(this.viewModel.saveAs());
        assertEquals(folder.resolve("Gun v1.2.rle"), this.viewModel.fileProperty().get());
        this.dialogs.setFile(folder.resolve("UPPER.RLE"));
        assertTrue(this.viewModel.saveAs());
        assertEquals(folder.resolve("UPPER.RLE"), this.viewModel.fileProperty().get());

        final var existing = Files.writeString(folder.resolve("existing.rle"), "old");
        this.dialogs.setFile(folder.resolve("existing"));
        assertFalse(this.viewModel.saveAs());
        assertEquals("old", Files.readString(existing));
        this.dialogs.setOverwrite(true);
        assertTrue(this.viewModel.saveAs());
        assertTrue(Files.readString(existing).startsWith("x = 3"));
    }

    @Test
    void savingKeepsUmlautsOfOlderFiles(@TempDir final Path folder) throws IOException {
        final var file = folder.resolve("old.rle");
        this.dialogs.setFile(file);
        Files.write(file, "#O Jürgen\nx = 1, y = 1\no!\n".getBytes(StandardCharsets.ISO_8859_1));
        this.viewModel.openFile();
        this.viewModel.save();

        assertTrue(Files.readString(file).startsWith("#O Jürgen\n"));
    }

    @Test
    void copiedWorldCanBePasted() {
        this.viewModel.copy();
        this.viewModel.paste();
        assertEquals(Worlds.GLIDER, this.viewModel.placingProperty().get().cells());

        this.viewModel.cancelPlacing();
        this.clipboard.setText(null);
        this.viewModel.paste();
        assertFalse(this.dialogs.getError().isEmpty());
        assertEquals(null, this.viewModel.placingProperty().get());
    }

    @Test
    void previewStaysUnderThePointerWhenTheViewChanges() {
        this.viewModel.beginPlacing(new Pattern("", List.of(), Rule.CONWAY, Worlds.of("O")));
        this.viewModel.pointerProperty().set(new Point2D(30, 40));
        this.viewModel.fitView();

        assertEquals(Optional.of(Generation.of(List.of(this.viewModel.getViewport().toCell(30, 40)))),
                this.viewModel.getPreview());
    }

    private void draw(final Cell cell) {
        this.viewModel.beginStroke(cell);
        this.viewModel.endStroke();
    }

    private static TextClipboard createClipboard() {
        return new TextClipboard() {

            private String text;

            @Override
            public String getText() {
                return this.text;
            }

            @Override
            public void setText(final String text) {
                this.text = text;
            }
        };
    }

    private void assertShows(final Generation generation, final long number) {
        assertEquals(new MainViewModel.Snapshot(generation, number), this.viewModel.getSnapshot());
    }
}
