package za.co.neroland.nerocreatures.ecosystem;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;

import za.co.neroland.nerocreatures.entity.tame.LivestockCreature;

/**
 * What ties one creature to the living world: the wild nest it calls home, or the migrating herd it
 * walks with. Session memory, never saved: a nest finds its residents again after a reload, and a herd's
 * animals live in the herd's record, not in a chunk.
 */
public final class EcosystemTie {

    @Nullable
    private BlockPos home;
    @Nullable
    private MigratingHerd herd;
    private int place;

    /** The nest this creature belongs to, or null. */
    @Nullable
    public BlockPos home() {
        return this.home;
    }

    public void setHome(@Nullable BlockPos nest) {
        this.home = nest == null ? null : nest.immutable();
    }

    /** The herd this creature walks with, or null. */
    @Nullable
    MigratingHerd herd() {
        return this.herd;
    }

    /** Its place in the herd ({@link MigrationRules#place}). */
    int place() {
        return this.place;
    }

    void join(MigratingHerd joined, int at) {
        this.herd = joined;
        this.place = at;
    }

    void leaveHerd() {
        this.herd = null;
    }

    /**
     * Whether {@code mob} is walking with a herd, which means its chunk must not save it. An animal a
     * player has taken up (see {@link #kept}) is let go here and now, so it is saved from this moment.
     */
    public static boolean walksWithHerd(Mob mob) {
        if (!(mob instanceof EcosystemMember member)) {
            return false;
        }
        EcosystemTie tie = member.ecosystemTie();
        if (tie.herd == null) {
            return false;
        }
        if (kept(mob)) {
            tie.herd.settle();
            return tie.herd != null;
        }
        return true;
    }

    /** Whether somebody keeps this animal now: tamed, named, leashed, fed, penned or carried. */
    static boolean kept(Mob mob) {
        return mob.isPersistenceRequired() || mob.requiresCustomPersistence() || mob.hasCustomName()
                || mob.isLeashed() || mob.isPassenger() || mob.isVehicle()
                || mob instanceof TamableAnimal tamable && tamable.isTame()
                || mob instanceof LivestockCreature livestock && livestock.isHusbanded()
                || mob instanceof Animal animal && animal.isInLove();
    }

    /** Whether the wild has a claim on this creature: alive, nobody's, and no gallery display. */
    public static boolean wild(Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && !kept(mob)
                && !za.co.neroland.nerocreatures.gallery.GalleryDisplays.isDisplay(mob);
    }
}
