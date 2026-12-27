package za.co.neroland.nerocreatures.conservatory;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Where a Glimmer Hare asks for the nearest wild nest. Whoever keeps the nests binds a {@link Finder}
 * during init; until then there are none and the hare simply never points. A finder must not load chunks.
 */
public final class NestFinder {

    /** How far a hare notices a nest, in blocks. */
    public static final int RADIUS = 96;

    @FunctionalInterface
    public interface Finder {
        /** The nearest nest within {@code radius} blocks of {@code from}, or {@code null}. */
        @Nullable
        BlockPos nearest(ServerLevel level, BlockPos from, int radius);
    }

    private static final Finder NONE = (level, from, radius) -> null;

    private static volatile Finder finder = NONE;

    private NestFinder() {
    }

    /** Binds the finder; {@code null} goes back to none. */
    public static void bind(@Nullable Finder newFinder) {
        finder = newFinder == null ? NONE : newFinder;
    }

    @Nullable
    public static BlockPos nearest(ServerLevel level, BlockPos from) {
        return finder.nearest(level, from, RADIUS);
    }
}
