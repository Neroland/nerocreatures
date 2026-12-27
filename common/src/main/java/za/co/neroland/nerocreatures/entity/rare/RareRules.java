package za.co.neroland.nerocreatures.entity.rare;

/** Numbers and small decisions of the three rare species. Pure and unit-tested. */
public final class RareRules {

    /** Products advance in 20-tick steps; an unloaded animal does not grow anything. */
    public static final int GROWTH_STEP = 20;
    public static final int MIN_PRODUCT_TICKS = 1200;
    public static final int PRODUCT_STAGES = 3;
    /** Most items one harvest gives, Bountiful included. */
    public static final int PRODUCT_CAP = 4;

    /** A hare sniffs for a nest this often, and points for this long. */
    public static final int POINT_INTERVAL = 600;
    public static final int POINT_TICKS = 60;
    /** Closer than this there is nothing left to point at. */
    public static final double POINT_MIN_DISTANCE = 6.0D;

    /** A strutter opens its fan about this often, for this long. */
    public static final int DISPLAY_INTERVAL = 300;
    public static final int DISPLAY_TICKS = 80;
    /** Somebody has to be this close to be worth it. */
    public static final double DISPLAY_RADIUS = 8.0D;

    /** An idle calf rises again this many ticks after it touched the ground, on average. */
    public static final int BOB_CHANCE = 6;
    /** The push up of one bob; with the calf's own gravity it rises about a third of a block. */
    public static final double BOB_LIFT = 0.11D;

    private RareRules() {
    }

    /** Ticks for a full product, from the species table (0 or less = the default). */
    public static int productTicks(int configured, int fallback) {
        return Math.max(MIN_PRODUCT_TICKS, configured <= 0 ? fallback : configured);
    }

    /** One harvest: the base plus the trait rolls, capped. */
    public static int yield(int base, int rolls) {
        return Math.max(0, Math.min(PRODUCT_CAP, base + Math.max(0, rolls - 1)));
    }

    /** Whether a nest at this squared distance is worth pointing at. */
    public static boolean pointsAt(double distanceSqr, int radius) {
        return distanceSqr >= POINT_MIN_DISTANCE * POINT_MIN_DISTANCE && distanceSqr <= (double) radius * radius;
    }

    /** Whether an idle calf bobs up this tick. {@code roll} is 0 to {@link #BOB_CHANCE} - 1. */
    public static boolean bobs(boolean grounded, boolean idle, boolean leashed, int roll) {
        return grounded && idle && !leashed && roll == 0;
    }
}
