package za.co.neroland.nerocreatures.titan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The titans' numbers: phases, damage, telegraphs, walking and when one comes or goes. */
class TitanRulesTest {

    private static final double NEAR = 1.0E-6D;

    @Test
    void phasesFollowHealth() {
        assertEquals(0, TitanRules.phase(1.0D));
        assertEquals(0, TitanRules.phase(0.61D));
        assertEquals(1, TitanRules.phase(0.6D));
        assertEquals(2, TitanRules.phase(0.25D));
        assertEquals(2, TitanRules.phase(0.0D));
    }

    @Test
    void theBodyIsWorthHittingOnlyOnceItsWeakPointsAreGone() {
        assertTrue(TitanRules.bodyShare(false, true) < TitanRules.bodyShare(true, false));
        assertTrue(TitanRules.bodyShare(true, false) < TitanRules.bodyShare(true, true));
        assertEquals(1.0F, TitanRules.bodyShare(true, true));
        for (TitanSpecies species : TitanSpecies.values()) {
            assertTrue(TitanRules.WEAK_POINT_SHARE * species.weakPoints().size() < 1.0D,
                    species + " must still stand when its last weak point breaks");
        }
    }

    @Test
    void moreHuntersMakeItTougherButNeverWithoutEnd() {
        assertEquals(1.0F, TitanRules.toughness(0));
        assertEquals(1.0F, TitanRules.toughness(1));
        for (int n = 2; n <= TitanRules.MAX_COUNTED_HUNTERS; n++) {
            assertTrue(TitanRules.toughness(n) > TitanRules.toughness(n - 1));
            assertTrue(TitanRules.toughness(n) < n, "a group is always quicker than one hunter");
        }
        assertEquals(TitanRules.toughness(TitanRules.MAX_COUNTED_HUNTERS), TitanRules.toughness(100));
    }

    @Test
    void everyBigAttackWarnsForMoreThanASecondAndLeavesABreather() {
        for (int phase = 0; phase < TitanRules.PHASES; phase++) {
            assertTrue(TitanRules.windup(phase) > 20);
            assertTrue(TitanRules.attackEvery(phase) > TitanRules.windup(phase) + 20);
            assertTrue(TitanRules.lowTicks(phase) >= 60);
        }
        for (TitanSpecies species : TitanSpecies.values()) {
            assertTrue(species.telegraph() > 20, species.id());
        }
    }

    @Test
    void theShockRingCanBeJumpedOrOutrun() {
        assertTrue(TitanRules.ringCatches(8.0D, 8.5D, 0.0D));
        assertFalse(TitanRules.ringCatches(8.0D, 8.5D, 0.6D), "in the air");
        assertFalse(TitanRules.ringCatches(8.0D, 10.0D, 0.0D), "not there yet");
        assertFalse(TitanRules.ringCatches(8.0D, 6.0D, 0.0D), "already past");
        assertFalse(TitanRules.ringCatches(8.0D, 8.0D, -6.0D), "down in a cave");
    }

    @Test
    void theSweepMissesUnderTheBellyAndBehind() {
        assertTrue(TitanRules.sweepCatches(7.0D, 0.0D, 3.0D, 11.0D));
        assertFalse(TitanRules.sweepCatches(1.0D, 0.0D, 3.0D, 11.0D), "under the belly");
        assertFalse(TitanRules.sweepCatches(-7.0D, 0.0D, 3.0D, 11.0D), "behind it");
        assertFalse(TitanRules.sweepCatches(14.0D, 0.0D, 3.0D, 11.0D), "out of reach");
    }

    @Test
    void theGustBlowsAhead() {
        assertTrue(TitanRules.gustCatches(10.0D, 2.0D, 20.0D));
        assertFalse(TitanRules.gustCatches(-1.0D, 0.0D, 20.0D));
        assertFalse(TitanRules.gustCatches(10.0D, 12.0D, 20.0D));
        assertFalse(TitanRules.gustCatches(21.0D, 0.0D, 20.0D));
    }

    @Test
    void turningTakesTheShortWayAndAFewDegreesAtATime() {
        assertEquals(172.0F, TitanRules.turn(170.0F, -170.0F, 2.0F), 1.0E-4F);
        assertEquals(-179.0F, TitanRules.turn(179.0F, -170.0F, 2.0F), 1.0E-4F);
        assertEquals(10.0F, TitanRules.turn(9.5F, 10.0F, 2.0F), 1.0E-4F);
        for (float d = -900.0F; d <= 900.0F; d += 45.0F) {
            float w = TitanRules.wrap(d);
            assertTrue(w >= -180.0F && w < 180.0F, d + " became " + w);
        }
    }

    @Test
    void theBodysOwnFrameGoesThereAndBack() {
        for (float yaw = -180.0F; yaw < 180.0F; yaw += 37.0F) {
            double x = TitanRules.worldX(100.0D, yaw, 5.0D, -3.0D);
            double z = TitanRules.worldZ(-40.0D, yaw, 5.0D, -3.0D);
            assertEquals(5.0D, TitanRules.forwardOf(x - 100.0D, z + 40.0D, yaw), NEAR);
            assertEquals(-3.0D, TitanRules.rightOf(x - 100.0D, z + 40.0D, yaw), NEAR);
        }
        // Yaw 0 looks south (+z) and has west (-x) at its right hand.
        assertEquals(1.0D, TitanRules.worldZ(0.0D, 0.0F, 1.0D, 0.0D), NEAR);
        assertEquals(-1.0D, TitanRules.worldX(0.0D, 0.0F, 0.0D, 1.0D), NEAR);
    }

    @Test
    void detoursTryBothSidesAllTheWayRound() {
        assertEquals(30.0F, TitanRules.detour(0, 1));
        assertEquals(-30.0F, TitanRules.detour(1, 1));
        assertEquals(-60.0F, TitanRules.detour(2, -1));
        assertEquals(180.0F, Math.abs(TitanRules.detour(TitanRules.DETOURS - 1, 1)));
    }

    @Test
    void heightIsFollowedGently() {
        double y = 64.0D;
        double before = 0.0D;
        for (int i = 0; i < 400; i++) {
            double next = TitanRules.followHeight(y, 80.0D);
            assertTrue(next >= y && next <= 80.0D, "never past the ground it follows");
            before = Math.max(before, next - y);
            y = next;
        }
        assertEquals(80.0D, y, 0.01D);
        assertTrue(before <= 0.5D);
    }

    @Test
    void itAppearsNearerThanItFolds() {
        double appear = TitanRules.APPEAR_RANGE * TitanRules.APPEAR_RANGE;
        assertTrue(TitanRules.appears(appear));
        assertFalse(TitanRules.outOfSight(appear));
        double between = 150.0D * 150.0D;
        assertFalse(TitanRules.appears(between));
        assertFalse(TitanRules.outOfSight(between));
        assertTrue(TitanRules.outOfSight(200.0D * 200.0D));
        assertTrue(TitanRules.ARRIVE_MIN > TitanRules.FOLD_RANGE, "a new one is never seen popping up");
    }

    @Test
    void itReturnsAfterTheConfiguredDays() {
        assertEquals(1_000L + 5L * 24_000L, TitanRules.returnsAt(1_000L, 5));
        assertEquals(1_000L, TitanRules.returnsAt(1_000L, 0));
        assertEquals(1_000L, TitanRules.returnsAt(1_000L, -3));
    }

    @Test
    void itHealsOnlyAfterARest() {
        assertEquals(0.5D, TitanRules.healed(0.5D, 1_000L, 0L, 200L));
        assertEquals(0.5D + TitanRules.HEAL_PER_MINUTE, TitanRules.healed(0.5D, 5_000L, 0L, 1_200L), NEAR);
        assertEquals(1.0D, TitanRules.healed(0.99D, 50_000L, 0L, 12_000L));
        assertFalse(TitanRules.regrown(11_999L, 0L));
        assertTrue(TitanRules.regrown(12_000L, 0L));
    }

    @Test
    void theWayIsToldRoughly() {
        assertEquals("south", TitanRules.compass(0.0D, 10.0D));
        assertEquals("north", TitanRules.compass(0.0D, -10.0D));
        assertEquals("east", TitanRules.compass(10.0D, 0.0D));
        assertEquals("west", TitanRules.compass(-10.0D, 0.0D));
        assertEquals("north_east", TitanRules.compass(10.0D, -10.0D));
        assertEquals("south_west", TitanRules.compass(-10.0D, 10.0D));
        assertEquals(50, TitanRules.roughDistance(3.0D));
        assertEquals(350, TitanRules.roughDistance(361.0D));
    }

    @Test
    void everySpeciesIsWhole() {
        for (TitanSpecies species : TitanSpecies.values()) {
            assertEquals(species, TitanSpecies.byId(species.id()).orElseThrow());
            assertTrue(species.weakPoints().size() >= 4 && species.weakPoints().size() <= 8, species.id());
            assertEquals(species.weakPoints().size(), Integer.bitCount(species.allBroken()));
            assertTrue(species.stride() > species.chaseSpeed(), species.id());
            for (TitanSpecies.Part part : species.weakPoints()) {
                assertTrue(part.up() - species.crouch() < 5.6D || species.flies(),
                        species.id() + ": a part must be in reach of a sword or an arrow while it is low");
            }
        }
        assertTrue(TitanSpecies.byId("cinder_tyrant").isEmpty());
        assertTrue(TitanSpecies.byId(null).isEmpty());
    }
}
