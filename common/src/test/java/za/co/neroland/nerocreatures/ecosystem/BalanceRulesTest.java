package za.co.neroland.nerocreatures.ecosystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.ecosystem.BalanceRules.Levels;
import za.co.neroland.nerocreatures.ecosystem.BalanceRules.Side;
import za.co.neroland.nerocreatures.ecosystem.BalanceRules.Word;

/** The wild balance: deaths lower it, days bring it back, and spawning follows. */
class BalanceRulesTest {

    private static final double PER_DAY = 8.0D;

    @Test
    void aPlayersKillWeighsTwice() {
        for (Side side : Side.values()) {
            assertEquals(BalanceRules.deathCost(side, false) * 2.0D, BalanceRules.deathCost(side, true));
        }
    }

    @Test
    void levelsStayBetweenZeroAndTheMost() {
        assertEquals(0.0D, new Levels(3.0D, 50.0D).minus(Side.GRAZERS, 40.0D).grazers());
        assertEquals(100.0D, new Levels(50.0D, 900.0D).predators());
        assertEquals(50.0D, new Levels(Double.NaN, 50.0D).grazers());
    }

    @Test
    void aHuntedRegionComesBackToTheBaseline() {
        Levels hunted = new Levels(40.0D, 42.0D);
        assertEquals(new Levels(48.0D, 50.0D), BalanceRules.nextDay(hunted, PER_DAY));
        assertEquals(Levels.NORMAL, BalanceRules.afterDays(hunted, 2, PER_DAY));
        assertEquals(hunted, BalanceRules.afterDays(hunted, 0, PER_DAY));
        assertEquals(hunted, BalanceRules.afterDays(hunted, -4, PER_DAY));
    }

    @Test
    void grazersClimbWithoutPredators() {
        Levels day = BalanceRules.nextDay(new Levels(50.0D, 10.0D), PER_DAY);
        assertEquals(58.0D, day.grazers());
        assertEquals(18.0D, day.predators());
        assertTrue(BalanceRules.afterDays(new Levels(50.0D, 0.0D), 3, PER_DAY).grazers() <= BalanceRules.GRAZERS_UNHUNTED);
    }

    @Test
    void predatorsTurnBoldThenStarveWithoutGrazers() {
        Levels bare = new Levels(5.0D, 50.0D);
        assertTrue(BalanceRules.predatorsBold(bare));
        assertTrue(BalanceRules.spawnFactor(bare, Side.PREDATORS) > 1.0D);
        assertTrue(BalanceRules.noticeFactor(bare) > 1.0D);
        assertTrue(BalanceRules.nextDay(bare, PER_DAY).predators() < 50.0D);
        assertEquals(1.0D, BalanceRules.noticeFactor(Levels.NORMAL));
    }

    @Test
    void everythingSettlesInTheEnd() {
        for (int grazers = 0; grazers <= 100; grazers += 10) {
            for (int predators = 0; predators <= 100; predators += 10) {
                Levels levels = BalanceRules.afterDays(new Levels(grazers, predators), 30, PER_DAY);
                assertTrue(levels.nearBaseline(), grazers + "/" + predators + " -> " + levels);
            }
        }
    }

    @Test
    void spawnFactorKeepsItsBounds() {
        assertEquals(1.0D, BalanceRules.spawnFactor(Levels.NORMAL, Side.GRAZERS));
        assertEquals(BalanceRules.MIN_FACTOR, BalanceRules.spawnFactor(new Levels(0.0D, 50.0D), Side.GRAZERS));
        assertEquals(BalanceRules.MAX_FACTOR, BalanceRules.spawnFactor(new Levels(0.0D, 100.0D), Side.PREDATORS));
    }

    @Test
    void aHealthyGroveMakesItsRegionPlentifulAndNoMore() {
        Levels levels = Levels.NORMAL;
        for (int day = 0; day < 20; day++) {
            levels = BalanceRules.groveDay(BalanceRules.nextDay(levels, PER_DAY), 1.0D, PER_DAY);
        }
        assertEquals(new Levels(BalanceRules.GROVE_LEVEL, BalanceRules.GROVE_LEVEL), levels);
        assertEquals(Word.PLENTIFUL, BalanceRules.word(BalanceRules.nextDay(levels, PER_DAY).grazers()));
        assertTrue(BalanceRules.afterDays(levels, 10, PER_DAY).nearBaseline());
    }

    @Test
    void aGroveNeverLowersALevelAndASickOneDoesNothing() {
        Levels teeming = new Levels(90.0D, 20.0D);
        assertEquals(90.0D, BalanceRules.groveDay(teeming, 1.0D, PER_DAY).grazers());
        assertTrue(BalanceRules.groveDay(teeming, 0.5D, PER_DAY).predators() > 20.0D);
        assertEquals(teeming, BalanceRules.groveDay(teeming, 0.0D, PER_DAY));
        assertEquals(teeming, BalanceRules.groveDay(teeming, Double.NaN, PER_DAY));
        assertEquals(teeming, BalanceRules.groveDay(teeming, -3.0D, PER_DAY));
    }

    @Test
    void levelsReadAsWords() {
        assertEquals(Word.STEADY, BalanceRules.word(BalanceRules.BASELINE));
        assertEquals(Word.TEEMING, BalanceRules.word(80.0D));
        assertEquals(Word.PLENTIFUL, BalanceRules.word(60.0D));
        assertEquals(Word.THIN, BalanceRules.word(39.9D));
        assertEquals(Word.SCARCE, BalanceRules.word(0.0D));
    }

    @Test
    void regionKeysGoThereAndBack() {
        assertEquals(0, BalanceRules.region(127));
        assertEquals(1, BalanceRules.region(128));
        assertEquals(-1, BalanceRules.region(-1));
        for (int x : new int[] {0, 5, -7, 234_000, -234_000}) {
            for (int z : new int[] {0, 9, -1, 234_000, -234_000}) {
                long key = BalanceRules.key(x, z);
                assertEquals(x, BalanceRules.keyX(key));
                assertEquals(z, BalanceRules.keyZ(key));
            }
        }
    }
}
