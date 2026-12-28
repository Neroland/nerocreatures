package za.co.neroland.nerocreatures.bestiary;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** When the Field Scanner looks at the country instead of at a creature. */
class IdleLookTest {

    /** How often the report comes up over a hold; a creature is in sight during {@code [from, to)}. */
    private static int reports(IdleLook look, long start, int ticks, int from, int to) {
        int reports = 0;
        for (int i = 0; i < ticks; i++) {
            if (look.tick(start + i, i < from || i >= to)) {
                reports++;
            }
        }
        return reports;
    }

    @Test
    void oneReportPerHold() {
        IdleLook look = new IdleLook();
        assertEquals(0, reports(look, 0L, IdleLook.LOOK_TICKS - 1, 0, 0));
        look = new IdleLook();
        assertEquals(1, reports(look, 0L, 400, 0, 0));
        assertEquals(1, reports(look, 500L, 400, 0, 0));
    }

    @Test
    void aScanIsNotALook() {
        assertEquals(0, reports(new IdleLook(), 0L, 400, 5, 30));
    }
}
