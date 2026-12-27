package za.co.neroland.nerocreatures.ecosystem;

/**
 * The numbers of wild nests and the territory around them. Pure; the world side is {@link WildNests},
 * {@link Territories} and {@code block/WildNestBlockEntity}.
 */
public final class WildNestRules {

    /** Wild nests keep at least this far apart. */
    public static final int SPACING = 96;
    /** Radius of the ground a nest's residents defend. */
    public static final int TERRITORY = 28;
    /** Residents chase this far past the edge, no further. */
    public static final int CHASE_MARGIN = 6;
    /** Residents drift no further than this from home. */
    public static final int HOME_RADIUS = 20;
    /** An intruder has to be this close to the nest to be worth a fight. */
    public static final int GUARDED = 18;

    /** A nest works while a player is this close. */
    public static final int ACTIVE_RANGE = 64;
    /** Ticks between two looks of one nest. */
    public static final int WORK_TICKS = 100;
    public static final int MAX_EGGS = 3;

    /** A nest this many days old is well established and holds one resident more. */
    private static final int ESTABLISHED_DAYS = 4;
    private static final long DAY_TICKS = 24000L;

    /** Never closer than this to the world's spawn point. */
    public static final int SPAWN_KEEP_OUT = 64;
    /** Ground players have spent more than this long on (in ticks) is somebody's home. */
    public static final long LIVED_IN_TICKS = 360_000L;

    /** How long residents stay angry with somebody who took an egg. */
    public static final long EGG_ANGER_TICKS = 900L;
    /** The entry notice shows at most this often per nest and visit. */
    public static final long NOTICE_TICKS = 6000L;

    /** What a look round the nest decides. */
    public enum Work {
        WAIT, LAY, HATCH
    }

    private WildNestRules() {
    }

    /** Whether a nest may be founded here at all, before anything is read from the world. */
    public static boolean mayFound(boolean enabled, double roll, double chance, int nestsInDimension, int cap,
            boolean otherNestNear) {
        return enabled && nestsInDimension < cap && !otherNestNear && roll < chance;
    }

    /** Whether {@code (x, z)} is far enough from the world spawn. */
    public static boolean awayFromSpawn(double dx, double dz, int protection) {
        double keep = Math.max(protection, SPAWN_KEEP_OUT);
        return dx * dx + dz * dz > keep * keep;
    }

    public static int residentCap(int setting, long ageTicks) {
        return ageTicks >= ESTABLISHED_DAYS * DAY_TICKS ? setting + 1 : setting;
    }

    /**
     * What happens when the raising time is up: an egg hatches while there is room for another
     * resident, else the nest is topped up.
     */
    public static Work work(int eggs, int residents, int cap, boolean room) {
        if (eggs > 0 && residents < cap && room) {
            return Work.HATCH;
        }
        return eggs < MAX_EGGS ? Work.LAY : Work.WAIT;
    }

    /** Whether the residents turn on this visitor. */
    public static boolean provoked(boolean enabled, long now, long enteredAt, int lingerTicks, long angryUntil,
            double distanceSqr) {
        if (now < angryUntil) {
            return distanceSqr <= (double) TERRITORY * TERRITORY;
        }
        return enabled && now - enteredAt >= lingerTicks && distanceSqr <= (double) GUARDED * GUARDED;
    }

    /** Whether a chase goes on: the target is still on the ground or just past its edge. */
    public static boolean chaseGoesOn(double targetToNestSqr) {
        double edge = TERRITORY + CHASE_MARGIN;
        return targetToNestSqr <= edge * edge;
    }

    /** Whether the entry notice shows again. */
    public static boolean noticeDue(long now, long lastNotice) {
        return lastNotice < 0L || now - lastNotice >= NOTICE_TICKS;
    }
}
