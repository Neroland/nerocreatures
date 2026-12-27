package za.co.neroland.nerocreatures.ecosystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.ecosystem.WildNestRules.Work;

/** Founding, raising and guarding a wild nest. */
class WildNestRulesTest {

    @Test
    void foundingAsksEveryCheapQuestion() {
        assertTrue(WildNestRules.mayFound(true, 0.01D, 0.04D, 3, 24, false));
        assertFalse(WildNestRules.mayFound(false, 0.01D, 0.04D, 3, 24, false));
        assertFalse(WildNestRules.mayFound(true, 0.04D, 0.04D, 3, 24, false));
        assertFalse(WildNestRules.mayFound(true, 0.01D, 0.04D, 24, 24, false));
        assertFalse(WildNestRules.mayFound(true, 0.0D, 0.04D, 0, 0, false));
        assertFalse(WildNestRules.mayFound(true, 0.01D, 0.04D, 3, 24, true));
    }

    @Test
    void theSpawnPointStaysFree() {
        assertFalse(WildNestRules.awayFromSpawn(30.0D, 30.0D, 0));
        assertTrue(WildNestRules.awayFromSpawn(65.0D, 0.0D, 0));
        assertFalse(WildNestRules.awayFromSpawn(65.0D, 0.0D, 100));
    }

    @Test
    void aNestRaisesUpToItsCapThenOnlyTopsUp() {
        assertEquals(Work.LAY, WildNestRules.work(0, 0, 3, true));
        assertEquals(Work.HATCH, WildNestRules.work(1, 2, 3, true));
        assertEquals(Work.LAY, WildNestRules.work(1, 3, 3, true));
        assertEquals(Work.LAY, WildNestRules.work(1, 0, 3, false));
        assertEquals(Work.WAIT, WildNestRules.work(WildNestRules.MAX_EGGS, 3, 3, true));
        assertEquals(3, WildNestRules.residentCap(3, 0L));
        assertEquals(4, WildNestRules.residentCap(3, 200_000L));
    }

    @Test
    void residentsWarnBeforeTheyFight() {
        int linger = 240;
        // Passing through: nothing. Staying close: a fight. Staying at the edge: nothing.
        assertFalse(WildNestRules.provoked(true, 1100L, 1000L, linger, 0L, 25.0D));
        assertTrue(WildNestRules.provoked(true, 1240L, 1000L, linger, 0L, 25.0D));
        assertFalse(WildNestRules.provoked(true, 9000L, 1000L, linger, 0L, 25.0D * 25.0D));
        assertFalse(WildNestRules.provoked(false, 9000L, 1000L, linger, 0L, 25.0D));
    }

    @Test
    void takingAnEggAngersAtOnceButOnlyOnTheirGround() {
        assertTrue(WildNestRules.provoked(false, 1001L, 1000L, 240, 1900L, 25.0D * 25.0D));
        assertFalse(WildNestRules.provoked(false, 1001L, 1000L, 240, 1900L, 40.0D * 40.0D));
        assertFalse(WildNestRules.provoked(false, 1900L, 1000L, 240, 1900L, 25.0D));
    }

    @Test
    void aChaseEndsPastTheEdge() {
        assertTrue(WildNestRules.chaseGoesOn(28.0D * 28.0D));
        assertTrue(WildNestRules.chaseGoesOn(34.0D * 34.0D));
        assertFalse(WildNestRules.chaseGoesOn(35.0D * 35.0D));
    }

    @Test
    void theNoticeShowsOnceInAWhile() {
        assertTrue(WildNestRules.noticeDue(10L, -1L));
        assertFalse(WildNestRules.noticeDue(100L, 10L));
        assertTrue(WildNestRules.noticeDue(10L + WildNestRules.NOTICE_TICKS, 10L));
    }
}
