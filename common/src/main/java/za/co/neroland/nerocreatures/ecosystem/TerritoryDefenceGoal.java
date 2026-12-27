package za.co.neroland.nerocreatures.ecosystem;

import java.util.EnumSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;

import za.co.neroland.nerocreatures.entity.ai.shared.CadenceTimer;

/**
 * A nest resident turns on whoever has no business on its ground ({@link Territories#intruder}) and lets go
 * at the edge; the hold-area goal then walks it home. The creature's own attack goals do the fighting.
 *
 * <p>Cost: idle without a nest. With one, once every {@value #LOOK_TICKS} ticks a pass over the players on
 * nest ground and, when none of them is a nuisance, one bounded entity search round the nest.
 */
final class TerritoryDefenceGoal extends Goal {

    private static final int LOOK_TICKS = 30;

    private final PathfinderMob mob;
    private final EcosystemTie tie;
    private final CadenceTimer cadence = new CadenceTimer(LOOK_TICKS);
    private LivingEntity intruder;

    TerritoryDefenceGoal(PathfinderMob mob, EcosystemTie tie) {
        this.mob = mob;
        this.tie = tie;
        this.setFlags(EnumSet.of(Goal.Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        BlockPos nest = this.tie.home();
        if (nest == null || this.mob.getTarget() != null || !(this.mob.level() instanceof ServerLevel level)
                || !this.cadence.ready(level.getGameTime(), this.mob.getId())) {
            return false;
        }
        this.intruder = Territories.intruder(level, this.mob, nest);
        return this.intruder != null;
    }

    @Override
    public void start() {
        this.mob.setTarget(this.intruder);
    }

    @Override
    public boolean canContinueToUse() {
        BlockPos nest = this.tie.home();
        return nest != null && this.intruder != null && this.mob.getTarget() == this.intruder
                && Territories.chaseGoesOn(this.intruder, nest);
    }

    @Override
    public void stop() {
        if (this.mob.getTarget() == this.intruder) {
            this.mob.setTarget(null);
            this.mob.getNavigation().stop();
        }
        this.intruder = null;
    }
}
