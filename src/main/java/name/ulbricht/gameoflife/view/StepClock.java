package name.ulbricht.gameoflife.view;

/// Decides for every frame whether the next generation is due.
///
/// At most one generation is due per frame. If the simulation cannot keep up, the missed generations are
/// dropped, not made up for.
final class StepClock {

    private static final double NANOSECONDS_PER_SECOND = 1e9;

    /// Frames do not arrive exactly on time. Without tolerance, a frame that is slightly early would skip a
    /// generation at 60 generations per second.
    private static final double TOLERANCE = 4e6;

    private boolean started;
    private double nextStep;

    /// Makes the first generation due with the next frame.
    void restart() {
        this.started = false;
    }

    /// Tells whether a generation is due and, if so, plans the following one.
    ///
    /// @param now   the time of the frame in nanoseconds
    /// @param speed the number of generations per second
    /// @return `true` if the simulation has to take a step now
    boolean isStepDue(final long now, final int speed) {
        final var interval = NANOSECONDS_PER_SECOND / speed;
        if (!this.started) {
            this.started = true;
            this.nextStep = now;
        }
        // a higher speed takes effect at once
        this.nextStep = Math.min(this.nextStep, now + interval);
        if (now + TOLERANCE < this.nextStep) {
            return false;
        }
        this.nextStep = Math.max(this.nextStep + interval, now);
        return true;
    }
}
