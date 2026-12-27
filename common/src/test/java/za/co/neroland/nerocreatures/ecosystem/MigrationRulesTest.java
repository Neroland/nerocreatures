package za.co.neroland.nerocreatures.ecosystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.ecosystem.MigrationRules.Fate;
import za.co.neroland.nerocreatures.ecosystem.MigrationRules.Stop;

/** The round a herd walks. */
class MigrationRulesTest {

    @Test
    void fatesOfAnAnimalInView() {
        assertEquals(Fate.STAYS, MigrationRules.fate(false, false, false, false));
        assertEquals(Fate.FOLDS, MigrationRules.fate(false, true, true, false));
        assertEquals(Fate.LEAVES, MigrationRules.fate(false, true, true, true));
    }

    @Test
    void aRoundHasThreeToFiveStopsThatSuit() {
        for (long seed = 0; seed < 200; seed++) {
            List<Stop> round = MigrationRules.round(1000, -500, (x, z) -> x > 900, new Random(seed));
            assertTrue(round.isEmpty() || round.size() >= MigrationRules.MIN_STOPS
                    && round.size() <= MigrationRules.MAX_STOPS);
            assertTrue(round.stream().allMatch(stop -> stop.x() > 900));
        }
    }

    @Test
    void theRoundStartsWhereTheHerdWasMet() {
        for (long seed = 0; seed < 50; seed++) {
            List<Stop> round = MigrationRules.round(64, 32, (x, z) -> true, new Random(seed));
            assertTrue(round.get(0).distance(64.0D, 32.0D) < 2.0D);
            assertTrue(round.size() >= MigrationRules.MIN_STOPS);
        }
    }

    @Test
    void noGroundNoHerd() {
        assertTrue(MigrationRules.round(0, 0, (x, z) -> false, new Random(1L)).isEmpty());
    }

    @Test
    void aHerdArrivesAndGoesOnToTheNext() {
        Stop to = new Stop(100, -40);
        double[] at = {0.0D, 0.0D};
        int steps = 0;
        while (!MigrationRules.arrived(at[0], at[1], to)) {
            double[] next = MigrationRules.step(at[0], at[1], to);
            assertTrue(Math.hypot(next[0] - at[0], next[1] - at[1]) <= MigrationRules.STEP_BLOCKS + 1.0E-9D);
            at = next;
            assertTrue(++steps < 200);
        }
        assertEquals(0, MigrationRules.nextStop(3, 4));
        assertEquals(1, MigrationRules.nextStop(0, 4));
        assertEquals(0, MigrationRules.nextStop(2, 0));
    }

    @Test
    void theHerdLooksAheadButNotPastItsGoal() {
        double[] far = MigrationRules.ahead(0.0D, 0.0D, new Stop(200, 0));
        assertEquals(MigrationRules.LOOK_AHEAD, far[0], 1.0E-9D);
        double[] near = MigrationRules.ahead(0.0D, 0.0D, new Stop(0, 9));
        assertEquals(9.0D, near[1]);
    }

    @Test
    void youngAreBornOnlyWhereGrazingIsGood() {
        assertTrue(MigrationRules.birth(4, 9, 50.0D));
        assertFalse(MigrationRules.birth(9, 9, 50.0D));
        assertFalse(MigrationRules.birth(1, 9, 50.0D));
        assertFalse(MigrationRules.birth(4, 9, 20.0D));
    }

    @Test
    void aNewHerdFitsTheSetting() {
        Random random = new Random(3L);
        for (int max = 4; max <= 24; max++) {
            for (int i = 0; i < 50; i++) {
                int size = MigrationRules.startSize(max, random);
                assertTrue(size >= 4 && size <= max);
            }
        }
    }

    @Test
    void nobodyStandsOnAnother() {
        for (int a = 0; a < 24; a++) {
            for (int b = 0; b < a; b++) {
                double[] pa = MigrationRules.place(a);
                double[] pb = MigrationRules.place(b);
                assertTrue(Math.hypot(pa[0] - pb[0], pa[1] - pb[1]) > 1.2D, a + "/" + b);
            }
        }
    }

    @Test
    void herdSpeciesAreListedOnce() {
        Set<String> ids = new HashSet<>();
        HerdSpecies.ALL.forEach(species -> assertTrue(ids.add(species.id())));
        assertEquals("rime_yak", HerdSpecies.of("rime_yak").id());
        assertEquals(null, HerdSpecies.of("void_crawler"));
    }
}
