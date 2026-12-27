package za.co.neroland.nerocreatures.titan;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

/**
 * What a titan may walk on. Reads loaded chunks only ({@code getChunkNow}); a place whose chunk is not
 * there is answered by its biome alone, which never loads one either.
 */
public final class TitanGround {

    /** Deeper water than this stops a titan. It wades through rivers. */
    private static final int DEEP = 5;

    /** Marks a column whose chunk is not loaded. */
    public static final int UNKNOWN = Integer.MIN_VALUE;

    private TitanGround() {
    }

    /** The height a titan stands at in this column (tree tops do not count), or {@link #UNKNOWN}. */
    public static int surface(ServerLevel level, double x, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
        if (chunk == null) {
            return UNKNOWN;
        }
        // The lower of the two: one leaves tree tops out, the other leaves water out.
        return 1 + Math.min(chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, bx & 15, bz & 15),
                chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx & 15, bz & 15));
    }

    private static int waterTop(ServerLevel level, int bx, int bz) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
        return chunk == null ? UNKNOWN : chunk.getHeight(Heightmap.Types.WORLD_SURFACE, bx & 15, bz & 15) + 1;
    }

    /** Sea, the world's edge and protected land are closed, loaded or not. */
    public static boolean closed(ServerLevel level, double x, double z) {
        BlockPos at = BlockPos.containing(x, level.getSeaLevel() + 8, z);
        if (!level.getWorldBorder().isWithinBounds(at.offset(16, 0, 16)) || !level.getWorldBorder().isWithinBounds(at.offset(-16, 0, -16))) {
            return true;
        }
        if (level.getBiome(at).is(BiomeTags.IS_OCEAN)) {
            return true;
        }
        return ClaimChecks.active() && ClaimChecks.isProtected(level, at);
    }

    /** {@link #closed}, or loaded ground that is deep water, a chasm or a cliff seen from {@code fromY}. */
    public static boolean blocked(ServerLevel level, double x, double z, double fromY, int maxStep) {
        int ground = surface(level, x, z);
        if (ground == UNKNOWN) {
            return true;
        }
        if (ground <= level.getMinY() + 1 || Math.abs(ground - fromY) > maxStep) {
            return true;
        }
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int top = waterTop(level, bx, bz);
        if (top - ground > DEEP && !level.getFluidState(new BlockPos(bx, ground + DEEP, bz)).isEmpty()) {
            return true;
        }
        return closed(level, x, z);
    }
}
