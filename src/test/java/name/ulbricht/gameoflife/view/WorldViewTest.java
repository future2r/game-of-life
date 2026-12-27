package name.ulbricht.gameoflife.view;

import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Slider;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import name.ulbricht.gameoflife.model.Cell;
import name.ulbricht.gameoflife.model.Generation;
import name.ulbricht.gameoflife.model.Worlds;

import static name.ulbricht.gameoflife.view.TestWindow.withWindow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Draws, moves and zooms with the mouse and looks at the result.
@ExtendWith(FxToolkit.class)
class WorldViewTest {

    @Test
    void leftButtonDrawsAndErases() throws Exception {
        withWindow(window -> {
            window.draw(new Cell(0, 0), new Cell(2, 0));
            assertEquals(Worlds.BLINKER, window.generation());
            assertEquals("Population: 3", window.text("populationLabel"));
            assertEquals("Extent: 3 × 1", window.text("extentLabel"));

            window.click(new Cell(1, 0));
            assertEquals(2, window.generation().population());
        });
    }

    @Test
    void rightButtonMovesTheWorldWithoutChangingIt() throws Exception {
        withWindow(window -> {
            final var before = window.viewModel().getViewport().toCell(300, 200);
            window.fire(MouseEvent.MOUSE_PRESSED, MouseButton.SECONDARY, 300, 200);
            window.fire(MouseEvent.MOUSE_DRAGGED, MouseButton.SECONDARY, 450, 170);
            window.fire(MouseEvent.MOUSE_RELEASED, MouseButton.SECONDARY, 450, 170);

            assertEquals(before, window.viewModel().getViewport().toCell(450, 170));
            assertEquals(Generation.EMPTY, window.generation());
        });
    }

    @Test
    void leftButtonDrawsAfterALostReleaseOfTheRightButton() throws Exception {
        withWindow(window -> {
            // a dialog has received the release
            window.press(MouseButton.SECONDARY, new Cell(5, 5));
            window.draw(new Cell(0, 0), new Cell(2, 0));

            assertEquals(Worlds.BLINKER, window.generation());
            assertNull(window.worldView().getCursor());
        });
    }

    @Test
    void wheelAndSliderShowTheSameZoom() throws Exception {
        withWindow(window -> {
            final var slider = window.<Slider>control("zoomSlider");
            final var before = window.viewModel().getViewport();
            final var pointer = window.worldView().localToScene(100, 100);
            window.worldView().fireEvent(InputEvents.scroll(pointer.getX(), pointer.getY(), 40));
            final var zoomed = window.viewModel().getViewport();
            assertTrue(zoomed.cellSize() > before.cellSize());
            assertEquals(before.toCell(100, 100), zoomed.toCell(100, 100));
            assertEquals(zoomed.cellSize(), Math.exp(slider.getValue()), 1e-9);

            slider.setValue(slider.getMax());
            assertEquals(Viewport.MAX_CELL_SIZE, window.viewModel().getViewport().cellSize(), 1e-9);
            assertEquals("40×", window.text("zoomLabel"));
            slider.setValue(slider.getMin());
            assertEquals(Viewport.MIN_CELL_SIZE, window.viewModel().getViewport().cellSize(), 1e-9);
        });
    }

    @Test
    void drawsCellsAndGridInTheColorsOfTheStyleSheet() throws Exception {
        withWindow(window -> {
            window.viewModel().edit(Worlds.of("O"));
            window.layout();
            assertEquals(TestWindow.LIGHT_CELL_COLOR, window.colorInCell(new Cell(0, 0)));
            assertEquals(TestWindow.LIGHT_BACKGROUND_COLOR, window.colorInCell(new Cell(1, 0)));

            final var gridCorner = window.positionOf(new Cell(3, 3), 0);
            assertNotEquals(TestWindow.LIGHT_BACKGROUND_COLOR, window.colorAt(gridCorner));
            window.<CheckMenuItem>control("gridMenuItem").setSelected(false);
            window.layout();
            assertEquals(TestWindow.LIGHT_BACKGROUND_COLOR, window.colorAt(gridCorner));
        });
    }
}
