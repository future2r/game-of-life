package name.ulbricht.gameoflife.model;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;

import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/// Measures the time to compute one generation of 10,000 living cells; see `CLAUDE.md` for the command.
///
/// The cells are spread randomly over squares of different size: from crowded to scattered.
class GenerationBenchmark {

    private static final int POPULATION = 10_000;
    private static final int WARM_UP_STEPS = 300;
    private static final int MEASURED_STEPS = 600;

    @ParameterizedTest
    @ValueSource(ints = {150, 200, 2_000})
    @EnabledIfSystemProperty(named = "benchmark", matches = "true")
    void measureNextGeneration(final int size) {
        final var world = randomWorld(size);
        for (var step = 0; step < WARM_UP_STEPS; step++) {
            world.next(Rule.CONWAY);
        }

        final var times = new long[MEASURED_STEPS];
        for (var step = 0; step < MEASURED_STEPS; step++) {
            final var begin = System.nanoTime();
            world.next(Rule.CONWAY);
            times[step] = System.nanoTime() - begin;
        }

        Arrays.sort(times);
        System.out.printf("%,d cells in %d x %d: median %.1f ms, 99%% below %.1f ms, maximum %.1f ms%n",
                world.population(), size, size, milliseconds(times[MEASURED_STEPS / 2]),
                milliseconds(times[MEASURED_STEPS * 99 / 100]), milliseconds(times[MEASURED_STEPS - 1]));
    }

    private static Generation randomWorld(final int size) {
        final var random = new Random(1);
        final var cells = new HashSet<Cell>();
        while (cells.size() < POPULATION) {
            cells.add(new Cell(random.nextInt(size), random.nextInt(size)));
        }
        return Generation.of(cells);
    }

    private static double milliseconds(final long nanoseconds) {
        return nanoseconds / 1e6;
    }
}
