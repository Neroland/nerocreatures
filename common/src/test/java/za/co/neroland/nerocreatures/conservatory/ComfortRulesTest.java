package za.co.neroland.nerocreatures.conservatory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.conservatory.ConservatoryScan.Pos;

class ComfortRulesTest {

    @Test
    void thePartsAddUpToAHundred() {
        int sum = 0;
        for (ComfortRules.Part part : ComfortRules.Part.values()) {
            sum += part.max();
        }
        assertEquals(100, sum);
        assertEquals(100, ComfortRules.comfort(ComfortRules.parts(72, 6, 15, 20, 3, 4, true, 3)));
    }

    @Test
    void anEmptyDarkRoomHasOnlySpace() {
        assertArrayEquals(new int[] {25, 0, 0, 0, 0, 0}, ComfortRules.parts(25, 0, 0, 0, 0, 0, false, 0));
    }

    @Test
    void crowdingLowersComfort() {
        int few = ComfortRules.comfort(ComfortRules.parts(48, 4, 14, 10, 3, 4, true, 2));
        int many = ComfortRules.comfort(ComfortRules.parts(48, 20, 14, 10, 3, 4, true, 2));
        assertTrue(many < few, many + " < " + few);
    }

    /** A plain first build with one pair is good enough for rare species, but not for rare eggs. */
    @Test
    void aSimpleRoomReachesSixty() {
        int comfort = ComfortRules.comfort(ComfortRules.parts(25, 2, 14, 3, 1, 1, true, 1));
        assertTrue(comfort >= ComfortRules.RARE_BREEDING_COMFORT, "comfort " + comfort);
        assertTrue(ComfortRules.comfort(ComfortRules.parts(25, 2, 14, 0, 0, 0, false, 1))
                < ComfortRules.RARE_BREEDING_COMFORT);
    }

    @Test
    void growthFollowsComfortAndPower() {
        assertEquals(0.0D, ComfortRules.extraGrowth(0, 2.0D, true));
        assertEquals(1.0D, ComfortRules.extraGrowth(100, 2.0D, false), 1.0E-9D);
        assertEquals(1.5D, ComfortRules.extraGrowth(100, 2.0D, true), 1.0E-9D);
        assertEquals(0.0D, ComfortRules.extraGrowth(100, 1.0D, true));
        assertEquals(50, ComfortRules.growthPercent(50, 2.0D, false));
    }

    @Test
    void extraGrowthNeverPassesTheTurningPoint() {
        assertEquals(-60, ComfortRules.ageAfter(-100, 40));
        assertTrue(ComfortRules.ageAfter(-10, 40) <= 0);
        assertTrue(ComfortRules.ageAfter(10, 40) >= 0);
        assertEquals(0, ComfortRules.ageAfter(0, 40));
    }

    @Test
    void groomingAndComfortRaiseTheTraitChance() {
        assertEquals(0.0D, ComfortRules.traitRerollChance(0, false));
        assertTrue(ComfortRules.traitRerollChance(0, true) > 0.0D);
        assertTrue(ComfortRules.traitRerollChance(100, true) > ComfortRules.traitRerollChance(100, false));
        assertTrue(ComfortRules.traitRerollChance(100, true) <= 1.0D);
    }

    @Test
    void oneHeartLeads() {
        Pos low = new Pos(5, 60, 5);
        Pos high = new Pos(1, 61, 1);
        assertTrue(ComfortRules.leads(low, List.of(high, low)));
        assertFalse(ComfortRules.leads(high, List.of(high, low)));
        assertTrue(ComfortRules.leads(high, List.of(high)));
    }

    @Test
    void statesSurviveTheWire() {
        for (ConservatoryState state : ConservatoryState.values()) {
            assertEquals(state, ConservatoryState.of(state.ordinal()));
        }
        assertEquals(ConservatoryState.UNLOADED, ConservatoryState.of(99));
        assertEquals(ConservatoryState.UNLOADED, ConservatoryState.of(-1));
    }

    @Test
    void theGapIsSaidInSteps() {
        String step = "screen.nerocreatures.conservatory.step.";
        assertEquals(List.of(new GapWords.Step(step + "above", 2), new GapWords.Step(step + "north", 3),
                new GapWords.Step(step + "east", 1)), GapWords.steps(1, 2, -3));
        assertEquals(List.of(new GapWords.Step(step + "below", 1), new GapWords.Step(step + "west", 4)),
                GapWords.steps(-4, -1, 0));
        assertEquals(List.of(), GapWords.steps(0, 0, 0));
    }
}
