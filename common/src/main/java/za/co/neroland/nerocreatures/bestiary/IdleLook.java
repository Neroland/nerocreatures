package za.co.neroland.nerocreatures.bestiary;

/**
 * Tells a scanner held up to look at the country from one that is after a creature: true once when nothing has
 * been in its sights for {@value #LOOK_TICKS} ticks of the same hold. A hold that has met a creature never counts,
 * so losing sight of one for a moment does not bring up the report. Pure.
 */
final class IdleLook {

    static final int LOOK_TICKS = 40;
    /** A longer pause than this between two ticks means a new hold. */
    private static final int GAP = 5;

    private long lastTick = Long.MIN_VALUE / 2L;
    private int ticks;
    private boolean met;

    boolean tick(long now, boolean nothing) {
        if (now - this.lastTick > GAP) {
            this.ticks = 0;
            this.met = false;
        }
        this.lastTick = now;
        if (!nothing) {
            this.met = true;
        }
        if (this.met) {
            return false;
        }
        return ++this.ticks == LOOK_TICKS;
    }
}
