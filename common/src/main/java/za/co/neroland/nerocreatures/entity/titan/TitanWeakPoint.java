package za.co.neroland.nerocreatures.entity.titan;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocreatures.titan.TitanSpecies;

/**
 * One place on a titan that can be hit: a weak point, or a piece of its hull. Invisible, never saved, made
 * again and carried by its titan, and it only passes hits on. An entity of its own rather than a loader's
 * multi-part hook, so that a sword, an arrow and the crosshair find it the same way everywhere.
 */
public class TitanWeakPoint extends Entity {

    private static final EntityDataAccessor<Integer> DATA_TITAN =
            SynchedEntityData.defineId(TitanWeakPoint.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_SPECIES =
            SynchedEntityData.defineId(TitanWeakPoint.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_INDEX =
            SynchedEntityData.defineId(TitanWeakPoint.class, EntityDataSerializers.INT);

    public TitanWeakPoint(EntityType<? extends TitanWeakPoint> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    void belongTo(TitanEntity titan, int index) {
        this.entityData.set(DATA_TITAN, titan.getId());
        this.entityData.set(DATA_SPECIES, titan.species().ordinal());
        this.entityData.set(DATA_INDEX, index);
        this.refreshDimensions();
        this.follow(titan);
    }

    /** Moves to its place on the titan. */
    void follow(TitanEntity titan) {
        TitanSpecies.Part part = this.part();
        if (part != null) {
            Vec3 at = titan.placeOf(part);
            this.setPos(at.x, at.y - part.size() * 0.5D, at.z);
        }
    }

    /** Whether this is a real weak point, not a piece of the hull that only passes hits on. */
    public boolean isWeakPoint() {
        return this.index() < TitanEntity.HULL;
    }

    private int index() {
        return this.entityData.get(DATA_INDEX);
    }

    @Nullable
    private TitanSpecies.Part part() {
        TitanSpecies[] all = TitanSpecies.values();
        int species = this.entityData.get(DATA_SPECIES);
        return species < 0 || species >= all.length ? null : TitanEntity.partOf(all[species], this.index());
    }

    @Nullable
    private TitanEntity titan() {
        return this.level().getEntity(this.entityData.get(DATA_TITAN)) instanceof TitanEntity titan ? titan : null;
    }

    @Override
    public void tick() {
        TitanEntity titan = this.titan();
        if (this.level() instanceof ServerLevel) {
            if (titan == null || !titan.isAlive()) {
                this.discard();
            }
            return;
        }
        TitanSpecies.Part part = this.part();
        if (titan == null || part == null) {
            return;
        }
        // Follows the titan the player sees, not the last position the server sent.
        this.follow(titan);
        if (this.index() < TitanEntity.HULL && !titan.isBroken(this.index()) && this.random.nextInt(6) == 0) {
            double reach = part.size() * 0.55D;
            this.level().addParticle(ParticleTypes.END_ROD, this.getX() + (this.random.nextDouble() - 0.5D) * 2.0D * reach,
                    this.getY() + this.random.nextDouble() * part.size(),
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 2.0D * reach, 0.0D, 0.02D, 0.0D);
        }
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return false;
        }
    *///?}
        TitanEntity titan = this.titan();
        // Something that hurts everything near it hits the body itself already.
        if (titan == null || source.getDirectEntity() == null) {
            return false;
        }
        return titan.struck(level, source, amount, this.index());
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        TitanSpecies.Part part = this.part();
        return part == null ? super.getDimensions(pose) : EntityDimensions.scalable((float) part.size(), (float) part.size());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_INDEX.equals(accessor) || DATA_SPECIES.equals(accessor)) {
            this.refreshDimensions();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TITAN, -1);
        builder.define(DATA_SPECIES, -1);
        builder.define(DATA_INDEX, 0);
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
    }
    //?} else {
    /*@Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    }
    *///?}
}
