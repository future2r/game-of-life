package name.ulbricht.gameoflife.view;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StepClockTest {

    private static final long SECOND = 1_000_000_000;

    private final StepClock clock = new StepClock();

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 24, 47, 60})
    void keepsTheSpeedWithUnevenFrames(final int speed) {
        final var seconds = 10;
        var steps = 0;
        for (var frame = 0; frame < 60 * seconds; frame++) {
            final var jitter = frame % 2 == 0 ? 1_000_000 : -1_000_000;
            if (this.clock.isStepDue(frame * SECOND / 60 + jitter, speed)) {
                steps++;
            }
        }

        assertEquals(speed * seconds, steps, 1);
    }

    @Test
    void doesNotMakeUpForMissedSteps() {
        assertTrue(this.clock.isStepDue(0, 10));
        assertTrue(this.clock.isStepDue(5 * SECOND, 10));
        // the delay is forgotten after one more step
        assertTrue(this.clock.isStepDue(5 * SECOND + 1, 10));
        assertFalse(this.clock.isStepDue(5 * SECOND + 2, 10));
    }

    @Test
    void higherSpeedTakesEffectAtOnce() {
        assertTrue(this.clock.isStepDue(0, 1));
        assertFalse(this.clock.isStepDue(SECOND / 10, 50));
        assertTrue(this.clock.isStepDue(SECOND / 10 + SECOND / 50, 50));
    }

    @Test
    void firstStepIsDueAtOnceAfterARestart() {
        assertTrue(this.clock.isStepDue(0, 1));
        assertFalse(this.clock.isStepDue(1, 1));
        this.clock.restart();
        assertTrue(this.clock.isStepDue(2, 1));
    }
}
