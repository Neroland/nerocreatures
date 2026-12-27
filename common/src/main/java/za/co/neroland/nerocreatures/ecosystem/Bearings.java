package za.co.neroland.nerocreatures.ecosystem;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/** Directions and distances in words. A report never holds a coordinate. */
public final class Bearings {

    /** The eight winds, clockwise from the north. */
    public enum Wind {
        NORTH, NORTH_EAST, EAST, SOUTH_EAST, SOUTH, SOUTH_WEST, WEST, NORTH_WEST;

        public Component text() {
            return Component.translatable("ecosystem.nerocreatures.wind." + this.name().toLowerCase(Locale.ROOT));
        }
    }

    /** A rough distance. */
    public enum Reach {
        HERE, CLOSE, NEAR, FAR;

        public Component text() {
            return Component.translatable("ecosystem.nerocreatures.reach." + this.name().toLowerCase(Locale.ROOT));
        }
    }

    private Bearings() {
    }

    /** The wind that points along {@code (dx, dz)}; north is negative z. */
    public static Wind wind(double dx, double dz) {
        double turn = Math.atan2(dx, -dz) / (Math.PI * 2.0D);
        return Wind.values()[Math.floorMod((int) Math.round(turn * 8.0D), 8)];
    }

    public static Reach reach(double distance) {
        if (distance < 12.0D) {
            return Reach.HERE;
        }
        if (distance < 48.0D) {
            return Reach.CLOSE;
        }
        return distance < 128.0D ? Reach.NEAR : Reach.FAR;
    }
}
