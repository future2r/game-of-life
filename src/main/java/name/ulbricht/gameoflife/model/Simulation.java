package name.ulbricht.gameoflife.model;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import static java.util.Objects.requireNonNull;

/// The course of a world over time: the current generation, the state it started from and the history of
/// its population.
///
/// The start state is generation 0. Every edit makes the changed world the new start state. The simulation
/// knows no clock; whoever uses it decides when to take the next step. It is not thread-safe.
public final class Simulation {

    /// The number of generations the population history covers at most.
    public static final int HISTORY_LIMIT = 1_000;

    private final Deque<Integer> populationHistory = new ArrayDeque<>();
    private Rule rule = Rule.CONWAY;
    private Generation start = Generation.EMPTY;
    private Generation current = Generation.EMPTY;
    private long generationNumber;

    /// Creates a simulation of an empty world with Conway's rule.
    public Simulation() {
        restartFrom(Generation.EMPTY);
    }

    /// Returns the rule.
    ///
    /// @return the rule that leads to the next generation
    public Rule getRule() {
        return this.rule;
    }

    /// Changes the rule. If it differs from the previous one, the current generation becomes the new start
    /// state.
    ///
    /// @param rule the new rule
    public void setRule(final Rule rule) {
        requireNonNull(rule);
        if (!rule.equals(this.rule)) {
            this.rule = rule;
            restartFrom(this.current);
        }
    }

    /// Returns the current generation.
    ///
    /// @return the current state of the world
    public Generation getCurrent() {
        return this.current;
    }

    /// Returns the number of the current generation.
    ///
    /// @return the number of steps since the start state
    public long getGenerationNumber() {
        return this.generationNumber;
    }

    /// Returns the population of the latest generations.
    ///
    /// @return a copy of the history, oldest value first; the last value belongs to the current generation
    public List<Integer> getPopulationHistory() {
        return List.copyOf(this.populationHistory);
    }

    /// Replaces the world by an edited one, which becomes the new start state.
    ///
    /// @param edited the new state of the world
    public void edit(final Generation edited) {
        restartFrom(requireNonNull(edited));
    }

    /// Moves on to the next generation.
    public void step() {
        this.current = this.current.next(this.rule);
        this.generationNumber++;
        recordPopulation();
    }

    /// Goes back to the start state.
    public void reset() {
        restartFrom(this.start);
    }

    private void restartFrom(final Generation generation) {
        this.start = generation;
        this.current = generation;
        this.generationNumber = 0;
        this.populationHistory.clear();
        recordPopulation();
    }

    private void recordPopulation() {
        if (this.populationHistory.size() == HISTORY_LIMIT) {
            this.populationHistory.removeFirst();
        }
        this.populationHistory.addLast(this.current.population());
    }
}
