package za.co.neroland.nerocreatures.ecosystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.ecosystem.Bearings.Reach;
import za.co.neroland.nerocreatures.ecosystem.Bearings.Wind;

/** Directions in words. */
class BearingsTest {

    @Test
    void eightWinds() {
        assertEquals(Wind.NORTH, Bearings.wind(0.0D, -10.0D));
        assertEquals(Wind.NORTH_EAST, Bearings.wind(10.0D, -10.0D));
        assertEquals(Wind.EAST, Bearings.wind(10.0D, 0.0D));
        assertEquals(Wind.SOUTH_EAST, Bearings.wind(10.0D, 10.0D));
        assertEquals(Wind.SOUTH, Bearings.wind(0.0D, 10.0D));
        assertEquals(Wind.SOUTH_WEST, Bearings.wind(-10.0D, 10.0D));
        assertEquals(Wind.WEST, Bearings.wind(-10.0D, 0.0D));
        assertEquals(Wind.NORTH_WEST, Bearings.wind(-10.0D, -10.0D));
        assertEquals(Wind.NORTH, Bearings.wind(-1.0D, -100.0D));
    }

    @Test
    void roughDistances() {
        assertEquals(Reach.HERE, Bearings.reach(0.0D));
        assertEquals(Reach.CLOSE, Bearings.reach(12.0D));
        assertEquals(Reach.NEAR, Bearings.reach(48.0D));
        assertEquals(Reach.FAR, Bearings.reach(128.0D));
        assertTrue(Bearings.reach(5000.0D) == Reach.FAR);
        assertFalse(Bearings.reach(47.0D) == Reach.NEAR);
    }
}
