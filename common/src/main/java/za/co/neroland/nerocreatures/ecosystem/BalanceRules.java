package za.co.neroland.nerocreatures.ecosystem;

/**
 * The arithmetic of the wild balance: how a region's grazers and predators fall when creatures die,
 * how they recover day by day, and what that does to natural spawning.
 *
 * <p>Two levels per region, 0 to 100 around a baseline of {@value #BASELINE}. They pull on each other
 * once a day: with few predators about the grazers climb to {@value #GRAZERS_UNHUNTED}; with few
 * grazers the predators turn bold at first (they range further and turn up more often) and then
 * starve down to {@value #PREDATORS_STARVED}.
 *
 * <p>Pure: numbers in, numbers out. The store is {@link WildBalance}.
 */
public final class BalanceRules {

    public static final int BASELINE = 50;
    public static final int MAX_LEVEL = 100;

    /** Where grazers settle while predators are scarce. */
    public static final int GRAZERS_UNHUNTED = 75;
    /** Where predators settle while grazers are scarce. */
    public static final int PREDATORS_STARVED = 35;
    /** Predators below this no longer hold the grazers down. */
    public static final int PREDATORS_SCARCE = 35;
    /** Grazers below this leave the predators hungry. */
    public static final int GRAZERS_SCARCE = 30;

    /** A region is this many chunks wide. */
    public static final int REGION_CHUNKS = 8;

    /** Regions kept per dimension. */
    public static final int MAX_REGIONS = 2048;

    /** A region this close to the baseline on both sides is ordinary country and is forgotten. */
    public static final double FORGET_WITHIN = 2.0D;

    /** Days worked out at most when a region is looked at again after a long time. */
    public static final int MAX_CATCH_UP_DAYS = 30;

    public static final double MIN_FACTOR = 0.25D;
    public static final double MAX_FACTOR = 2.0D;

    /** Extra spawn weight of hungry predators. */
    private static final double BOLD_WEIGHT = 1.4D;
    /** How much further hungry predators notice prey. */
    private static final double BOLD_NOTICE = 1.25D;

    /** Lost from the predators' or the grazers' side when a wild nest of theirs is destroyed. */
    public static final double NEST_DESTROYED = 8.0D;
    /** Lost when an egg is taken from a wild nest. */
    public static final double EGG_TAKEN = 1.0D;

    /** How far a healthy grove of living trees lifts the country around it, no further. */
    public static final int GROVE_LEVEL = 70;
    /** What such a grove adds in a day on top of what the region gives back. */
    public static final double GROVE_GAIN = 4.0D;

    /** Which side of the balance a creature stands on. */
    public enum Side {
        GRAZERS, PREDATORS
    }

    /** One region's two levels. */
    public record Levels(double grazers, double predators) {

        public static final Levels NORMAL = new Levels(BASELINE, BASELINE);

        public Levels {
            grazers = clampLevel(grazers);
            predators = clampLevel(predators);
        }

        public double of(Side side) {
            return side == Side.GRAZERS ? this.grazers : this.predators;
        }

        public Levels minus(Side side, double amount) {
            return side == Side.GRAZERS ? new Levels(this.grazers - amount, this.predators)
                    : new Levels(this.grazers, this.predators - amount);
        }

        /** Whether this is ordinary country, not worth a row. */
        public boolean nearBaseline() {
            return Math.abs(this.grazers - BASELINE) <= FORGET_WITHIN
                    && Math.abs(this.predators - BASELINE) <= FORGET_WITHIN;
        }
    }

    /** How a level reads, for the Field Scanner and the command. */
    public enum Word {
        TEEMING, PLENTIFUL, STEADY, THIN, SCARCE;

        public String key() {
            return "ecosystem.nerocreatures.word." + this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private BalanceRules() {
    }

    private static double clampLevel(double level) {
        // A damaged save must not spread NaN through every spawn weight.
        return Double.isNaN(level) ? BASELINE : Math.max(0.0D, Math.min(MAX_LEVEL, level));
    }

    /** What one natural creature's death costs its side. A player's kill weighs twice as much. */
    public static double deathCost(Side side, boolean byPlayer) {
        double cost = side == Side.GRAZERS ? 2.0D : 3.0D;
        return byPlayer ? cost * 2.0D : cost;
    }

    /** One day of recovery and of the two sides pulling on each other. */
    public static Levels nextDay(Levels now, double perDay) {
        double grazerTarget = now.predators() < PREDATORS_SCARCE ? GRAZERS_UNHUNTED : BASELINE;
        double predatorTarget = now.grazers() < GRAZERS_SCARCE ? PREDATORS_STARVED : BASELINE;
        return new Levels(step(now.grazers(), grazerTarget, perDay), step(now.predators(), predatorTarget, perDay));
    }

    /** {@code days} of recovery at once, for a region nobody looked at for a while. */
    public static Levels afterDays(Levels then, long days, double perDay) {
        Levels levels = then;
        for (long i = Math.min(days, MAX_CATCH_UP_DAYS); i > 0; i--) {
            levels = nextDay(levels, perDay);
        }
        return levels;
    }

    /**
     * What one good day of a grove does for its region: both sides rise towards {@value #GROVE_LEVEL}, faster
     * the healthier the grove is ({@code health} from 0 to 1). A side above that is left as it is.
     */
    public static Levels groveDay(Levels now, double health, double perDay) {
        double share = Double.isNaN(health) ? 0.0D : Math.max(0.0D, Math.min(1.0D, health));
        double by = (Math.max(0.0D, perDay) + GROVE_GAIN) * share;
        return new Levels(lift(now.grazers(), by), lift(now.predators(), by));
    }

    private static double lift(double level, double by) {
        return level >= GROVE_LEVEL ? level : Math.min(GROVE_LEVEL, level + by);
    }

    private static double step(double level, double target, double perDay) {
        double by = Math.max(0.0D, perDay);
        return level < target ? Math.min(target, level + by) : Math.max(target, level - by);
    }

    /** Hungry predators: more daring, until they starve. */
    public static boolean predatorsBold(Levels levels) {
        return levels.grazers() < GRAZERS_SCARCE;
    }

    /** What a natural spawn weight is multiplied by, between {@value #MIN_FACTOR} and {@value #MAX_FACTOR}. */
    public static double spawnFactor(Levels levels, Side side) {
        double factor = levels.of(side) / BASELINE;
        if (side == Side.PREDATORS && predatorsBold(levels)) {
            factor *= BOLD_WEIGHT;
        }
        return Math.max(MIN_FACTOR, Math.min(MAX_FACTOR, factor));
    }

    /** What a predator's search radius is multiplied by. */
    public static double noticeFactor(Levels levels) {
        return predatorsBold(levels) ? BOLD_NOTICE : 1.0D;
    }

    public static Word word(double level) {
        if (level >= 80.0D) {
            return Word.TEEMING;
        }
        if (level >= 60.0D) {
            return Word.PLENTIFUL;
        }
        if (level >= 40.0D) {
            return Word.STEADY;
        }
        return level >= 20.0D ? Word.THIN : Word.SCARCE;
    }

    /** The region coordinate of a block coordinate. */
    public static int region(int block) {
        return Math.floorDiv(block, REGION_CHUNKS * 16);
    }

    /** Both region coordinates in one key. */
    public static long key(int regionX, int regionZ) {
        return (long) regionX << 32 | regionZ & 0xFFFFFFFFL;
    }

    public static int keyX(long key) {
        return (int) (key >> 32);
    }

    public static int keyZ(long key) {
        return (int) key;
    }
}
