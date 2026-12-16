package name.ulbricht.gameoflife.model;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SimulationTest {

    private static final Rule HIGH_LIFE = Rule.parse("B36/S23");

    private Simulation simulation;

    @BeforeEach
    void createSimulation() {
        this.simulation = new Simulation();
    }

    @Test
    void startsWithAnEmptyConwayWorld() {
        assertEquals(Rule.CONWAY, this.simulation.getRule());
        assertEquals(Generation.EMPTY, this.simulation.getCurrent());
        assertEquals(0, this.simulation.getGenerationNumber());
        assertEquals(List.of(0), this.simulation.getPopulationHistory());
    }

    @Test
    void stepMovesOnByOneGeneration() {
        this.simulation.edit(Worlds.R_PENTOMINO);
        this.simulation.step();

        assertEquals(Worlds.advance(Worlds.R_PENTOMINO, 1), this.simulation.getCurrent());
        assertEquals(1, this.simulation.getGenerationNumber());
        assertEquals(List.of(5, 6), this.simulation.getPopulationHistory());
    }

    @Test
    void stepAppliesTheSelectedRule() {
        this.simulation.setRule(Rule.parse("B/S"));
        this.simulation.edit(Worlds.GLIDER);
        this.simulation.step();

        assertEquals(Generation.EMPTY, this.simulation.getCurrent());
    }

    @Test
    void resetGoesBackToTheStart() {
        this.simulation.edit(Worlds.GLIDER);
        this.simulation.step();
        this.simulation.step();
        this.simulation.reset();

        assertStartsFrom(Worlds.GLIDER);
    }

    @Test
    void editBecomesTheNewStart() {
        this.simulation.edit(Worlds.R_PENTOMINO);
        this.simulation.step();
        this.simulation.edit(Worlds.GLIDER);
        assertStartsFrom(Worlds.GLIDER);

        this.simulation.step();
        this.simulation.reset();
        assertStartsFrom(Worlds.GLIDER);
    }

    @Test
    void newRuleMakesTheCurrentGenerationTheStart() {
        this.simulation.edit(Worlds.GLIDER);
        this.simulation.step();
        final var current = this.simulation.getCurrent();
        this.simulation.setRule(HIGH_LIFE);
        assertStartsFrom(current);

        this.simulation.step();
        this.simulation.reset();
        assertStartsFrom(current);
        assertEquals(HIGH_LIFE, this.simulation.getRule());
    }

    @Test
    void selectingTheSameRuleChangesNothing() {
        this.simulation.edit(Worlds.GLIDER);
        this.simulation.step();
        this.simulation.setRule(Rule.parse("B3/S23"));

        assertEquals(1, this.simulation.getGenerationNumber());
    }

    @Test
    void historyKeepsOnlyTheLatestGenerations() {
        this.simulation.edit(Worlds.R_PENTOMINO);
        for (var step = 0; step < Simulation.HISTORY_LIMIT; step++) {
            this.simulation.step();
        }

        final var history = this.simulation.getPopulationHistory();
        assertEquals(Simulation.HISTORY_LIMIT, history.size());
        assertEquals(6, history.getFirst());
        assertEquals(this.simulation.getCurrent().population(), history.getLast());
    }

    private void assertStartsFrom(final Generation expected) {
        assertEquals(expected, this.simulation.getCurrent());
        assertEquals(0, this.simulation.getGenerationNumber());
        assertEquals(List.of(expected.population()), this.simulation.getPopulationHistory());
    }
}
