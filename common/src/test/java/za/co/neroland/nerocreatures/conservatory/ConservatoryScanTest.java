package za.co.neroland.nerocreatures.conservatory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.conservatory.ConservatoryScan.Cell;
import za.co.neroland.nerocreatures.conservatory.ConservatoryScan.Pos;
import za.co.neroland.nerocreatures.conservatory.ConservatoryScan.Result;
import za.co.neroland.nerocreatures.conservatory.ConservatoryScan.Status;

class ConservatoryScanTest {

    /** A 7x7 glasshouse, inside 1..5 by 1..4 by 1..5, on a stone floor; the heart stands in the middle. */
    private static final class House implements ConservatoryScan.Probe {
        final Map<Pos, Cell> cells = new HashMap<>();
        final Pos heart = new Pos(3, 1, 3);
        int probes;

        House(int size, int height) {
            for (int x = 0; x <= size + 1; x++) {
                for (int z = 0; z <= size + 1; z++) {
                    this.cells.put(new Pos(x, 0, z), Cell.WALL);
                    this.cells.put(new Pos(x, height + 1, z), Cell.GLASS);
                    for (int y = 1; y <= height; y++) {
                        if (x == 0 || z == 0 || x == size + 1 || z == size + 1) {
                            this.cells.put(new Pos(x, y, z), Cell.WALL);
                        }
                    }
                }
            }
            this.cells.put(this.heart, Cell.HEART);
        }

        House set(int x, int y, int z, Cell cell) {
            this.cells.put(new Pos(x, y, z), cell);
            return this;
        }

        @Override
        public Cell at(int x, int y, int z) {
            this.probes++;
            return this.cells.getOrDefault(new Pos(x, y, z), Cell.AIR);
        }

        Result scan(int max) {
            ConservatoryScan scan = new ConservatoryScan(this.heart, max);
            for (int i = 0; i < 10_000 && !scan.step(this, 32); i++) {
                assertFalse(scan.done());
            }
            return scan.result();
        }
    }

    private static House house() {
        return new House(5, 4);
    }

    @Test
    void aClosedGlasshouseCounts() {
        Result result = house().scan(4096);
        assertEquals(Status.CLOSED, result.status());
        assertEquals(100, result.cells().size());
        assertEquals(25, result.columns());
        assertEquals(100, result.roofPercent());
        assertEquals(ConservatoryState.WORKING, ConservatoryState.of(result, true));
        assertEquals(ConservatoryState.SECOND_HEART, ConservatoryState.of(result, false));
    }

    @Test
    void furnishingsAreCounted() {
        Result result = house().set(1, 1, 1, Cell.WATER).set(2, 1, 1, Cell.WATER).set(5, 1, 5, Cell.PLANT)
                .set(0, 2, 3, Cell.HEDGE).set(4, 1, 4, Cell.TROUGH).set(1, 1, 5, Cell.HEART).scan(4096);
        assertEquals(Status.CLOSED, result.status());
        assertEquals(2, result.water());
        assertEquals(2, result.plants().size());
        assertEquals(List.of(new Pos(4, 1, 4)), result.troughs());
        assertEquals(2, result.hearts().size());
        assertEquals(25, result.columns());
    }

    @Test
    void aDoorIsAWall() {
        assertEquals(Status.CLOSED, house().set(3, 1, 0, Cell.DOOR).set(3, 2, 0, Cell.DOOR).scan(4096).status());
    }

    @Test
    void aHoleInTheRoofIsNamed() {
        Result result = house().set(4, 5, 2, Cell.AIR).scan(4096);
        assertEquals(Status.OPEN, result.status());
        assertEquals(new Pos(4, 5, 2), result.hole());
        assertEquals(ConservatoryState.OPEN, ConservatoryState.of(result, true));
    }

    @Test
    void aHoleAboveTheHeartIsNamed() {
        Result result = house().set(3, 5, 3, Cell.AIR).scan(4096);
        assertEquals(Status.OPEN, result.status());
        assertEquals(3, result.hole().x());
        assertEquals(3, result.hole().z());
    }

    @Test
    void aHoleInAWallIsNamed() {
        Result result = house().set(0, 2, 4, Cell.AIR).scan(4096);
        assertEquals(Status.OPEN, result.status());
        assertEquals(new Pos(0, 2, 4), result.hole());
    }

    @Test
    void aHoleInTheFloorOverAClosedCellarOnlyMakesTheRoomBigger() {
        House house = house().set(2, 0, 2, Cell.AIR);
        for (int[] side : new int[][] {{1, 2}, {3, 2}, {2, 1}, {2, 3}}) {
            house.set(side[0], -1, side[1], Cell.WALL);
        }
        house.set(2, -2, 2, Cell.WALL);
        Result result = house.scan(4096);
        assertEquals(Status.CLOSED, result.status());
        assertEquals(102, result.cells().size());
        assertEquals(25, result.columns());
    }

    @Test
    void aDarkRoofDoesNotCount() {
        House house = house();
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 4; z++) {
                house.set(x, 5, z, Cell.WALL);
            }
        }
        Result result = house.scan(4096);
        assertEquals(20, result.roofPercent());
        assertEquals(ConservatoryState.DARK_ROOF, ConservatoryState.of(result, true));
    }

    @Test
    void theCapHolds() {
        assertEquals(Status.TOO_BIG, house().scan(99).status());
        assertEquals(Status.CLOSED, house().scan(100).status());
    }

    @Test
    void unloadedGroundEndsTheScan() {
        assertEquals(Status.UNLOADED, house().set(0, 1, 3, Cell.UNLOADED).scan(4096).status());
    }

    @Test
    void theBudgetIsKeptAndTheCostStaysLow() {
        House house = new House(16, 16);
        ConservatoryScan scan = new ConservatoryScan(house.heart, 4096);
        assertFalse(scan.step(house, 1));
        int steps = 1;
        while (!scan.step(house, 256)) {
            steps++;
        }
        assertEquals(4096, scan.result().cells().size());
        assertTrue(steps <= 17, "steps " + steps);
        assertTrue(house.probes < 4096 * 10, "probes " + house.probes);
    }
}
