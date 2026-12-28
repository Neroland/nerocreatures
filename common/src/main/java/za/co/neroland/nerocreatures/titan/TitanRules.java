package za.co.neroland.nerocreatures.titan;

/**
 * Every number and decision of the titans that needs no world: phases, damage, pace, when one appears
 * near a player and when it folds away again. Pure; pinned by {@code TitanRulesTest}.
 */
public final class TitanRules {

    /** A titan stands in the world while a player is this near (blocks, horizontally). */
    public static final double APPEAR_RANGE = 128.0D;
    /** ... and folds back into its record once nobody is within this. The gap stops flicker. */
    public static final double FOLD_RANGE = 176.0D;
    /** Seconds without anybody inside {@link #FOLD_RANGE} before it folds. */
    public static final int FOLD_SECONDS = 10;
    /** A new titan starts at least this far from the player it is placed for, and at most the second. */
    public static final int ARRIVE_MIN = 220;
    public static final int ARRIVE_MAX = 420;
    /** Ticks a world waits for its very first titan. */
    public static final long FIRST_ARRIVAL_TICKS = 12_000L;
    public static final long DAY_TICKS = 24_000L;

    /** Share of damage the body takes while any weak point still holds. */
    public static final float BODY_SHARE = 0.2F;
    /** Share of damage the body takes once every weak point is broken and it is back on its feet. */
    public static final float OPEN_BODY_SHARE = 0.6F;
    /** What one weak point takes before it breaks, as a share of the titan's full health. */
    public static final double WEAK_POINT_SHARE = 0.08D;
    /** Ticks a weak point ignores further hits after one. */
    public static final int WEAK_POINT_GRACE = 8;
    public static final int STAGGER_TICKS = 300;
    public static final int PHASE_STAGGER_TICKS = 160;

    public static final double PHASE_TWO = 0.6D;
    public static final double PHASE_THREE = 0.25D;
    public static final int PHASES = 3;

    /** Every further hunter makes it this much tougher, up to {@link #MAX_COUNTED_HUNTERS}. */
    public static final double TOUGHER_PER_HUNTER = 0.35D;
    public static final int MAX_COUNTED_HUNTERS = 8;

    /** Ticks after the last hit during which it stays angry. */
    public static final int ANGER_TICKS = 600;
    /** Ticks after the last hit before it starts to heal. */
    public static final long HEAL_DELAY_TICKS = 1_200L;
    /** Share of full health it heals per minute out of a fight. */
    public static final double HEAL_PER_MINUTE = 0.04D;
    /** Ticks after the last hit after which broken parts have grown back (never during a hunt). */
    public static final long REGROW_TICKS = 12_000L;

    private TitanRules() {
    }

    // --- the fight -------------------------------------------------------------------

    /** 0, 1 or 2: full of fight, hurt (60%), desperate (25%). */
    public static int phase(double healthShare) {
        if (healthShare <= PHASE_THREE) {
            return 2;
        }
        return healthShare <= PHASE_TWO ? 1 : 0;
    }

    /** What part of a hit on the body counts. */
    public static float bodyShare(boolean allBroken, boolean staggered) {
        if (!allBroken) {
            return BODY_SHARE;
        }
        return staggered ? 1.0F : OPEN_BODY_SHARE;
    }

    /** Divides every hit: 1 for one hunter, a little more for each one that joins. */
    public static float toughness(int hunters) {
        int counted = Math.max(1, Math.min(MAX_COUNTED_HUNTERS, hunters));
        return (float) (1.0D + TOUGHER_PER_HUNTER * (counted - 1));
    }

    public static float weakPointHealth(double maxHealth) {
        return (float) (maxHealth * WEAK_POINT_SHARE);
    }

    /** Ticks between two attacks, start to start. */
    public static int attackEvery(int phase) {
        return switch (phase) {
            case 0 -> 130;
            case 1 -> 100;
            default -> 80;
        };
    }

    /** How long it warns before a big attack lands. Never under a second. */
    public static int windup(int phase) {
        return phase >= 2 ? 28 : 32;
    }

    /** What a flyer needs on top to come down before its sails are in reach. */
    public static final int DIVE_TICKS = 35;

    /** Ticks it stays low after a big attack (a walker) or a dive (a flyer): the time to reach high parts. */
    public static int lowTicks(int phase) {
        return phase >= 2 ? 60 : 80;
    }

    /** Whether a shock ring at {@code radius} catches somebody at {@code distance} whose feet are {@code height} up. */
    public static boolean ringCatches(double radius, double distance, double height) {
        return Math.abs(radius - distance) <= 0.9D && height >= -2.5D && height < 0.45D;
    }

    /** Whether a leg sweep catches somebody: in front, between the legs' reach. Under the belly is safe. */
    public static boolean sweepCatches(double forward, double right, double inner, double outer) {
        double distance = Math.sqrt(forward * forward + right * right);
        return distance >= inner && distance <= outer && forward > -0.35D * distance;
    }

    /** Whether a gust catches somebody: a cone ahead. */
    public static boolean gustCatches(double forward, double right, double reach) {
        return forward > 0.0D && forward <= reach && Math.abs(right) <= 3.0D + forward * 0.45D;
    }

    // --- walking ----------------------------------------------------------------------

    /** The heading after turning from {@code from} towards {@code to} by at most {@code step} degrees. */
    public static float turn(float from, float to, float step) {
        float left = wrap(to - from);
        return wrap(from + Math.max(-step, Math.min(step, left)));
    }

    public static float wrap(float degrees) {
        float d = degrees % 360.0F;
        if (d >= 180.0F) {
            d -= 360.0F;
        }
        return d < -180.0F ? d + 360.0F : d;
    }

    /** The heading (Minecraft yaw) that points along {@code dx, dz}. */
    public static float headingTo(double dx, double dz) {
        return wrap((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D));
    }

    /** X of a place given in the body's own frame. */
    public static double worldX(double x, float yaw, double forward, double right) {
        double r = Math.toRadians(yaw);
        return x - Math.sin(r) * forward - Math.cos(r) * right;
    }

    /** Z of a place given in the body's own frame. */
    public static double worldZ(double z, float yaw, double forward, double right) {
        double r = Math.toRadians(yaw);
        return z + Math.cos(r) * forward - Math.sin(r) * right;
    }

    /** How far ahead of the body {@code dx, dz} (world, from its origin) lies. */
    public static double forwardOf(double dx, double dz, float yaw) {
        double r = Math.toRadians(yaw);
        return -Math.sin(r) * dx + Math.cos(r) * dz;
    }

    /** How far to the body's right {@code dx, dz} (world, from its origin) lies. */
    public static double rightOf(double dx, double dz, float yaw) {
        double r = Math.toRadians(yaw);
        return -Math.cos(r) * dx - Math.sin(r) * dz;
    }

    /** Headings to try, relative to the present one, when the way ahead is closed. {@code side} is 1 or -1. */
    public static float detour(int attempt, int side) {
        int step = attempt / 2 + 1;
        return step * 30.0F * ((attempt & 1) == 0 ? side : -side);
    }

    public static final int DETOURS = 12;

    /** How fast the body follows the smoothed ground: gently, faster the further off it is. */
    public static double followHeight(double y, double wanted) {
        double off = wanted - y;
        double step = Math.min(Math.abs(off), 0.06D + Math.abs(off) * 0.08D);
        return y + Math.signum(off) * Math.min(step, 0.5D);
    }

    // --- coming and going ---------------------------------------------------------------

    public static boolean appears(double distanceSqr) {
        return distanceSqr <= APPEAR_RANGE * APPEAR_RANGE;
    }

    public static boolean outOfSight(double distanceSqr) {
        return distanceSqr > FOLD_RANGE * FOLD_RANGE;
    }

    public static long returnsAt(long now, int days) {
        return now + Math.max(0, days) * DAY_TICKS;
    }

    /** Health share after {@code ticks} of rest. */
    public static double healed(double share, long now, long lastFight, long ticks) {
        if (share >= 1.0D || now - lastFight < HEAL_DELAY_TICKS) {
            return share;
        }
        return Math.min(1.0D, share + HEAL_PER_MINUTE * ticks / 1_200.0D);
    }

    public static boolean regrown(long now, long lastFight) {
        return now - lastFight >= REGROW_TICKS;
    }

    /** One of eight compass words ({@code north_east}) for the way from a player to {@code dx, dz}. */
    public static String compass(double dx, double dz) {
        String[] names = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};
        int index = Math.floorMod(Math.round(headingTo(dx, dz) / 45.0F), 8);
        return names[index];
    }

    /** A rough distance: to the nearest 50 blocks, never exact and never 0. */
    public static int roughDistance(double distance) {
        return Math.max(50, (int) Math.round(distance / 50.0D) * 50);
    }
}
