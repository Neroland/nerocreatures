package za.co.neroland.nerocreatures.ecosystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.ecosystem.MigrationRules.Fate;

/**
 * No animal of a migrating herd is ever doubled or lost: every way an animal can go in or out of the world,
 * then all of them at random.
 */
class HerdLedgerTest {

    /** What the world side does with a fate. */
    private static void settle(HerdLedger herd, Fate fate, boolean takenYoung, boolean stillYoung) {
        switch (fate) {
            case FOLDS -> herd.fold(takenYoung, stillYoung);
            case LEAVES -> herd.lost(takenYoung);
            case STAYS -> { }
        }
    }

    private static HerdLedger shown(int adults, int young) {
        HerdLedger herd = new HerdLedger(adults, young);
        while (herd.stored() > 0) {
            assertTrue(herd.takeOut(herd.nextIsYoung()));
        }
        assertEquals(adults + young, herd.out());
        return herd;
    }

    @Test
    void showingAndHidingKeepsTheCount() {
        HerdLedger herd = shown(5, 1);
        assertEquals(6, herd.total());
        assertFalse(herd.takeOut(false));
        assertFalse(herd.takeOut(true));
        for (int i = 0; i < 5; i++) {
            herd.fold(false, false);
        }
        herd.fold(true, true);
        assertEquals(6, herd.stored());
        assertEquals(5, herd.adults());
        assertEquals(1, herd.young());
    }

    @Test
    void chunkUnloadPutsAnAnimalBack() {
        HerdLedger herd = shown(4, 0);
        settle(herd, MigrationRules.fate(false, true, true, false), false, false);
        assertEquals(4, herd.total());
        assertEquals(1, herd.stored());
    }

    @Test
    void serverStopSavesTheWholeHerd() {
        HerdLedger herd = shown(4, 2);
        herd.lost(false);
        // What is written while three grown ones and two young stand in the world.
        HerdLedger loaded = new HerdLedger(herd.adults(), herd.young());
        assertEquals(5, loaded.total());
        assertEquals(5, loaded.stored());
        assertEquals(0, loaded.out());
        // The animals fold when the server unloads them, before or after that write: the same herd either way.
        for (int i = 0; i < 3; i++) {
            settle(herd, MigrationRules.fate(false, true, true, false), false, false);
        }
        settle(herd, MigrationRules.fate(false, true, true, false), true, true);
        settle(herd, MigrationRules.fate(false, true, true, false), true, true);
        assertEquals(loaded.adults(), herd.adults());
        assertEquals(loaded.young(), herd.young());
    }

    @Test
    void deathTamingCaptureAndOtherWorldsTakeOneOut() {
        List<Fate> ways = List.of(
                MigrationRules.fate(true, false, false, false),
                MigrationRules.fate(true, true, true, false),
                MigrationRules.fate(false, false, false, true),
                MigrationRules.fate(false, true, false, false));
        HerdLedger herd = shown(5, 0);
        int left = 5;
        for (Fate way : ways) {
            assertEquals(Fate.LEAVES, way);
            settle(herd, way, false, false);
            assertEquals(--left, herd.total());
        }
        assertEquals(1, herd.out());
        assertFalse(herd.empty());
        herd.lost(false);
        assertTrue(herd.empty());
    }

    @Test
    void anAnimalSettledTwiceCountsOnce() {
        HerdLedger herd = shown(1, 0);
        herd.fold(false, false);
        herd.fold(false, false);
        herd.lost(false);
        assertEquals(1, herd.total());
        assertEquals(1, herd.stored());
    }

    @Test
    void aYoungOneThatGrewUpComesBackGrown() {
        HerdLedger herd = shown(2, 1);
        herd.fold(true, false);
        assertEquals(3, herd.adults());
        assertEquals(0, herd.young());
    }

    @Test
    void aDayGrowsTheYoungAndBringsAtMostOne() {
        HerdLedger herd = new HerdLedger(4, 1);
        herd.day(true);
        assertEquals(5, herd.adults());
        assertEquals(1, herd.young());
        herd.day(false);
        assertEquals(6, herd.adults());
        assertEquals(0, herd.young());
    }

    @Test
    void aDamagedRecordIsEmptyNotNegative() {
        assertTrue(new HerdLedger(-3, -1).empty());
    }

    @Test
    void nothingAppearsOrVanishesWhateverHappens() {
        Random random = new Random(20L);
        for (int round = 0; round < 200; round++) {
            HerdLedger herd = new HerdLedger(random.nextInt(12), random.nextInt(3));
            int expected = herd.total();
            List<Boolean> out = new ArrayList<>();
            for (int step = 0; step < 300; step++) {
                int what = random.nextInt(4);
                if (what <= 1) {
                    boolean young = herd.nextIsYoung();
                    if (herd.takeOut(young)) {
                        out.add(young);
                    }
                } else if (!out.isEmpty()) {
                    boolean young = out.remove(random.nextInt(out.size()));
                    if (what == 2) {
                        herd.fold(young, young && random.nextBoolean());
                    } else if (random.nextInt(10) == 0) {
                        herd.lost(young);
                        expected--;
                    } else {
                        herd.fold(young, young);
                    }
                }
                assertEquals(expected, herd.total());
                assertEquals(out.size(), herd.out());
                assertEquals(expected - out.size(), herd.stored());
            }
        }
    }
}
