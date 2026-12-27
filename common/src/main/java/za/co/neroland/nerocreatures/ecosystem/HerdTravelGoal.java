package za.co.neroland.nerocreatures.ecosystem;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;

import za.co.neroland.nerocreatures.entity.ai.shared.CadenceTimer;

/**
 * Walks a herd animal along with its herd. The herd's middle moves over the map at a walking pace
 * ({@link MigratingHerd}); each animal keeps to its own place round it, so the group wanders along in loose
 * order and grazes where the herd rests.
 *
 * <p>Cost: idle without a herd. With one, a short path at most once every {@value #LOOK_TICKS} ticks, only when
 * the animal has fallen behind.
 */
final class HerdTravelGoal extends Goal {

    private static final int LOOK_TICKS = 30;
    /** Behind its place by this much (squared), an animal sets off. */
    private static final double SET_OFF_SQR = 5.0D * 5.0D;
    /** While the herd rests its animals may wander this far (squared). */
    private static final double GRAZE_SQR = 12.0D * 12.0D;
    /** Further behind than this (squared), it hurries. */
    private static final double HURRY_SQR = 16.0D * 16.0D;

    private final PathfinderMob mob;
    private final EcosystemTie tie;
    private final CadenceTimer cadence = new CadenceTimer(LOOK_TICKS);

    HerdTravelGoal(PathfinderMob mob, EcosystemTie tie) {
        this.mob = mob;
        this.tie = tie;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        MigratingHerd herd = this.tie.herd();
        if (herd == null || !(this.mob.level() instanceof ServerLevel level)
                || !this.cadence.ready(level.getGameTime(), this.mob.getId())) {
            return false;
        }
        return this.behindSqr(herd) > (herd.grazing() ? GRAZE_SQR : SET_OFF_SQR);
    }

    @Override
    public void start() {
        MigratingHerd herd = this.tie.herd();
        if (herd == null || !(this.mob.level() instanceof ServerLevel level)) {
            return;
        }
        double[] place = MigrationRules.place(this.tie.place());
        double x = herd.x() + place[0];
        double z = herd.z() + place[1];
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        if (!level.isLoaded(net.minecraft.core.BlockPos.containing(x, this.mob.getY(), z))) {
            return;
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
        this.mob.getNavigation().moveTo(x, y, z, this.behindSqr(herd) > HURRY_SQR ? 1.3D : 1.0D);
    }

    @Override
    public boolean canContinueToUse() {
        return this.tie.herd() != null && !this.mob.getNavigation().isDone();
    }

    private double behindSqr(MigratingHerd herd) {
        double[] place = MigrationRules.place(this.tie.place());
        double dx = herd.x() + place[0] - this.mob.getX();
        double dz = herd.z() + place[1] - this.mob.getZ();
        return dx * dx + dz * dz;
    }
}
