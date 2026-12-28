package za.co.neroland.nerocreatures.ecosystem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * How a migrating herd travels: a round of three to five grazing grounds, walked at an animal's pace
 * with a rest at each. Pure; the world side is {@link MigratingHerds}.
 */
public final class MigrationRules {

    /** Ticks between two steps of every herd. */
    public static final int STEP_TICKS = 20;
    /** Blocks a herd covers in one step: a walking animal, not a running one. */
    public static final double STEP_BLOCKS = 1.4D;

    /** A herd looks this far ahead for water it cannot cross. */
    public static final double LOOK_AHEAD = 24.0D;

    public static final int MIN_STOPS = 3;
    public static final int MAX_STOPS = 5;
    /** The round is about this wide, measured from its middle. */
    private static final int MIN_ROUND = 110;
    private static final int MAX_ROUND = 220;

    /** A herd rests this long (in steps) on a grazing ground. */
    public static final int GRAZE_STEPS = 240;
    /** Steps without its animals keeping up before the herd gives up on this way. */
    public static final int BLOCKED_STEPS = 45;

    /** Animals appear while a player is this close. */
    public static final int SHOW_RANGE = 96;
    /** Animals go back into the record once nobody is this close. */
    public static final int HIDE_RANGE = 128;
    /** Never right in front of somebody. */
    public static final int APPEAR_CLEAR = 16;
    /** An animal this far from its herd, with nobody watching, is taken back. */
    public static final int STRAY_RANGE = 56;
    /** The herd waits for its animals when their middle is further behind than this. */
    public static final double WAIT_RANGE = 14.0D;

    /** New herds keep this far from the others. */
    public static final int HERD_SPACING = 400;
    /** A small herd that grows does so only where the grazers are at least this well off. */
    public static final double GOOD_GRAZING = 40.0D;
    /** A herd is this close when a player counts as having seen it. */
    public static final int SEEN_RANGE = 24;

    /** What becomes of an animal that is out in the world. */
    public enum Fate {
        /** Still with the herd. */
        STAYS,
        /** Unloaded alive: back into the record. */
        FOLDS,
        /** Dead, gone elsewhere, or somebody's animal now. */
        LEAVES
    }

    /** One stop of a round. */
    public record Stop(int x, int z) {
        double distance(double px, double pz) {
            return Math.hypot(this.x - px, this.z - pz);
        }
    }

    /** Which ground a herd accepts; asked without loading a chunk. */
    @FunctionalInterface
    public interface Ground {
        boolean suits(int x, int z);
    }

    private MigrationRules() {
    }

    /**
     * The fate of an animal that is out.
     *
     * @param dead     dying or dead
     * @param removed  no longer in this world
     * @param unloaded removed only because its chunk was unloaded or the server stops
     * @param kept     tamed, named, leashed, fed, penned, ridden: a player's animal now
     */
    public static Fate fate(boolean dead, boolean removed, boolean unloaded, boolean kept) {
        if (dead || kept) {
            return Fate.LEAVES;
        }
        if (removed) {
            return unloaded ? Fate.FOLDS : Fate.LEAVES;
        }
        return Fate.STAYS;
    }

    /**
     * A round of grazing grounds that starts near {@code (x, z)}. Every stop has to suit; a stop that does
     * not is tried closer in, then left out.
     *
     * @return the stops in walking order, or an empty list when fewer than {@value #MIN_STOPS} suit
     */
    public static List<Stop> round(int x, int z, Ground ground, RandomGenerator random) {
        int wanted = MIN_STOPS + random.nextInt(MAX_STOPS - MIN_STOPS + 1);
        double start = random.nextDouble() * Math.PI * 2.0D;
        double radius = MIN_ROUND + random.nextDouble() * (MAX_ROUND - MIN_ROUND);
        // The middle lies one radius away, so the first stop is where the herd was met.
        double middleX = x - Math.cos(start) * radius;
        double middleZ = z - Math.sin(start) * radius;
        List<Stop> stops = new ArrayList<>(wanted);
        for (int i = 0; i < wanted; i++) {
            double angle = start + Math.PI * 2.0D * i / wanted;
            for (double reach = 1.0D; reach > 0.3D; reach -= 0.3D) {
                double out = i == 0 ? radius : radius * reach * (0.85D + random.nextDouble() * 0.3D);
                int sx = (int) Math.round(middleX + Math.cos(angle) * out);
                int sz = (int) Math.round(middleZ + Math.sin(angle) * out);
                if (ground.suits(sx, sz)) {
                    stops.add(new Stop(sx, sz));
                    break;
                }
            }
        }
        return stops.size() >= MIN_STOPS ? List.copyOf(stops) : List.of();
    }

    /** Where one step from {@code (x, z)} towards {@code to} ends. */
    public static double[] step(double x, double z, Stop to) {
        double distance = to.distance(x, z);
        if (distance <= STEP_BLOCKS) {
            return new double[] {to.x(), to.z()};
        }
        return new double[] {x + (to.x() - x) / distance * STEP_BLOCKS, z + (to.z() - z) / distance * STEP_BLOCKS};
    }

    /** The ground a herd at {@code (x, z)} looks at before it goes on: a little way ahead, never past its goal. */
    public static double[] ahead(double x, double z, Stop to) {
        double distance = to.distance(x, z);
        if (distance <= LOOK_AHEAD) {
            return new double[] {to.x(), to.z()};
        }
        return new double[] {x + (to.x() - x) / distance * LOOK_AHEAD, z + (to.z() - z) / distance * LOOK_AHEAD};
    }

    public static boolean arrived(double x, double z, Stop to) {
        return to.distance(x, z) < 0.5D;
    }

    public static int nextStop(int stop, int stops) {
        return stops <= 0 ? 0 : (stop + 1) % stops;
    }

    /** Whether a herd gets a young one today. */
    public static boolean birth(int total, int max, double grazers) {
        return total >= 2 && total < max && grazers >= GOOD_GRAZING;
    }

    /** How many animals a new herd starts with. */
    public static int startSize(int max, RandomGenerator random) {
        int least = Math.min(4, max);
        return least + random.nextInt(Math.max(1, max - least + 1));
    }

    /** The n-th animal's place round the herd's middle, spread like seeds so nobody stands on another. */
    public static double[] place(int index) {
        double angle = index * 2.399963D;
        double out = 1.8D * Math.sqrt(index + 0.5D);
        return new double[] {Math.cos(angle) * out, Math.sin(angle) * out};
    }
}
