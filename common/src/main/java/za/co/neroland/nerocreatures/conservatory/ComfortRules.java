package za.co.neroland.nerocreatures.conservatory;

import za.co.neroland.nerocreatures.trait.TraitSet;

/**
 * What a conservatory is worth: comfort from 0 to 100 in six parts, and what comfort does to the animals
 * inside. Pure and unit-tested; {@code wiki/Conservatory.md} states the same numbers.
 */
public final class ComfortRules {

    /** The six parts of comfort, in the order the screen lists them. The points add up to 100. */
    public enum Part {
        SPACE("space", 25),
        LIGHT("light", 15),
        PLANTS("plants", 20),
        WATER("water", 10),
        FOOD("food", 15),
        VARIETY("variety", 15);

        private final String key;
        private final int max;

        Part(String key, int max) {
            this.key = key;
            this.max = max;
        }

        public String key() {
            return this.key;
        }

        public int max() {
            return this.max;
        }
    }

    /** Percent of the roof that must let light in. */
    public static final int MIN_ROOF_PERCENT = 40;
    /** The smallest floor a room may have. */
    public static final int MIN_COLUMNS = 9;
    /** Residents that count, for space, for variety and for the effects. */
    public static final int MAX_RESIDENTS = 24;
    /** Floor blocks per animal for full space. */
    public static final int FLOOR_PER_ANIMAL = 12;
    /** One plant for every so many floor blocks gives full marks for plants. */
    public static final int FLOOR_PER_PLANT = 5;
    /** Water blocks for full marks. */
    public static final int FULL_WATER = 4;
    /** Rare species only breed from this comfort up. */
    public static final int RARE_BREEDING_COMFORT = 60;
    /** Two ordinary species may lay a rare egg from this comfort up. */
    public static final int RARE_PAIR_COMFORT = 70;
    /** How much more a powered heart adds. */
    public static final double POWERED_BONUS = 1.5D;
    /** The chance of a second trait roll at full comfort. */
    public static final double TRAIT_REROLL_AT_FULL = 0.35D;

    private ComfortRules() {
    }

    /** The points of every part, in {@link Part} order. */
    public static int[] parts(int columns, int residents, int light, int plantBlocks, int plantKinds, int water,
            boolean food, int species) {
        int animals = Math.max(1, Math.min(MAX_RESIDENTS, residents));
        int[] points = new int[Part.values().length];
        points[Part.SPACE.ordinal()] = share(Part.SPACE, columns, animals * FLOOR_PER_ANIMAL);
        points[Part.LIGHT.ordinal()] = share(Part.LIGHT, light - 3, 11);
        points[Part.PLANTS.ordinal()] = share(Part.PLANTS, plantBlocks, Math.max(4, columns / FLOOR_PER_PLANT));
        points[Part.WATER.ordinal()] = share(Part.WATER, water, FULL_WATER);
        points[Part.FOOD.ordinal()] = food ? Part.FOOD.max() : 0;
        points[Part.VARIETY.ordinal()] = Math.min(9, Math.max(0, species) * 3)
                + Math.min(6, Math.max(0, plantKinds) * 2);
        return points;
    }

    private static int share(Part part, int have, int full) {
        if (have <= 0 || full <= 0) {
            return 0;
        }
        return have >= full ? part.max() : part.max() * have / full;
    }

    public static int comfort(int[] parts) {
        int sum = 0;
        for (int part : parts) {
            sum += part;
        }
        return Math.max(0, Math.min(100, sum));
    }

    /**
     * Extra growth per tick for the young, and extra rest per tick for parents: 0 without comfort,
     * {@code factor - 1} at full comfort, half as much again while powered.
     */
    public static double extraGrowth(int comfort, double factor, boolean powered) {
        double extra = Math.max(0.0D, factor - 1.0D) * Math.max(0, Math.min(100, comfort)) / 100.0D;
        return powered ? extra * POWERED_BONUS : extra;
    }

    /** {@link #extraGrowth} as the percent the screen shows. */
    public static int growthPercent(int comfort, double factor, boolean powered) {
        return (int) Math.round(extraGrowth(comfort, factor, powered) * 100.0D);
    }

    /**
     * An age counter after {@code extra} ticks: the young (below zero) grow towards 0, parents (above
     * zero) rest towards 0, and neither passes it.
     */
    public static int ageAfter(int age, int extra) {
        if (extra <= 0 || age == 0) {
            return age;
        }
        return age < 0 ? Math.min(0, age + extra) : Math.max(0, age - extra);
    }

    /** The chance that a young animal gets a second trait roll; the better of the two stays. */
    public static double traitRerollChance(int comfort, boolean groomed) {
        double chance = TRAIT_REROLL_AT_FULL * Math.max(0, Math.min(100, comfort)) / 100.0D;
        return groomed ? Math.min(1.0D, chance + 0.5D) : chance;
    }

    /** The better of two trait rolls: Radiant first, then two different traits over the same one twice. */
    public static TraitSet better(TraitSet first, TraitSet second) {
        if (first.isRadiant() != second.isRadiant()) {
            return second.isRadiant() ? second : first;
        }
        return second.effectiveIds().size() > first.effectiveIds().size() ? second : first;
    }

    /** Of several hearts in one room, the one that works: the lowest, then north, then west. */
    public static boolean leads(ConservatoryScan.Pos self, Iterable<ConservatoryScan.Pos> hearts) {
        for (ConservatoryScan.Pos other : hearts) {
            int order = Integer.compare(other.y(), self.y());
            order = order != 0 ? order : Integer.compare(other.z(), self.z());
            order = order != 0 ? order : Integer.compare(other.x(), self.x());
            if (order < 0) {
                return false;
            }
        }
        return true;
    }
}
