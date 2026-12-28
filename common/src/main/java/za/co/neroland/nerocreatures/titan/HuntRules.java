package za.co.neroland.nerocreatures.titan;

/** The Hunt Horn's and the called hunt's decisions. Pure; pinned by {@code HuntRulesTest}. */
public final class HuntRules {

    /** The horn calls the hunt within this many blocks of a titan. */
    public static final double CALL_RANGE = 64.0D;
    /** The horn tells the way to a titan within this. */
    public static final double HEAR_RANGE = 1_000.0D;
    /** Everybody within this sees the bar and hears that a hunt was called. */
    public static final double BAR_RANGE = 96.0D;
    /** Seconds with nobody near before a hunt is given up. */
    public static final int GIVE_UP_SECONDS = 180;
    /** Tracks lead to a titan within this. */
    public static final double TRACKS_RANGE = 600.0D;

    // What a won hunt pays each hunter, and what is split by share on top (boss/BossRewards).
    public static final int BASE_PLATE = 2;
    public static final int POOL_PLATE = 10;
    public static final int BASE_SINEW = 2;
    public static final int POOL_SINEW = 8;
    public static final int BASE_SAIL = 1;
    public static final int POOL_SAIL = 4;

    /** What the horn does. */
    public enum Answer { CALL, ALREADY_CALLED, FAR, NOTHING }

    private HuntRules() {
    }

    /**
     * @param titanThere  a titan roams this world
     * @param embodied    ... and stands in the world right now
     * @param hunted      ... and a hunt for it is already on
     * @param distance    blocks to it, horizontally
     */
    public static Answer answer(boolean titanThere, boolean embodied, boolean hunted, double distance) {
        if (!titanThere || distance > HEAR_RANGE) {
            return Answer.NOTHING;
        }
        if (!embodied || distance > CALL_RANGE) {
            return Answer.FAR;
        }
        return hunted ? Answer.ALREADY_CALLED : Answer.CALL;
    }

    /** Seconds nobody has been near, after one more second. */
    public static int emptySeconds(int before, boolean somebodyNear) {
        return somebodyNear ? 0 : before + 1;
    }

    public static boolean givenUp(int emptySeconds) {
        return emptySeconds >= GIVE_UP_SECONDS;
    }

    /** A thing every hunter gets, plus a part of a pool by share. Nothing from the pool under the floor. */
    public static int part(int base, int pool, float share, float floor) {
        return base + (share >= floor ? Math.round(pool * share) : 0);
    }
}
