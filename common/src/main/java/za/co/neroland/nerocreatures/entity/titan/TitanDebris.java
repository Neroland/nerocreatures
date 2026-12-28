package za.co.neroland.nerocreatures.entity.titan;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * A boulder shed by a Mountainback or a shard thrown by a Skyrafter. It flies one arc to where it was aimed,
 * bursts, hurts only what its titan is fighting and leaves nothing behind: no block, no item.
 */
public class TitanDebris extends Entity implements ItemSupplier {

    static final int BOULDER = 0;
    static final int SHARD = 1;

    private static final double GRAVITY = 0.06D;
    private static final int LONGEST_FLIGHT = 80;
    private static final EntityDataAccessor<Integer> DATA_KIND =
            SynchedEntityData.defineId(TitanDebris.class, EntityDataSerializers.INT);

    @Nullable
    private TitanEntity titan;
    private int flight = LONGEST_FLIGHT;

    public TitanDebris(EntityType<? extends TitanDebris> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Sets it on the arc that reaches the target after {@code ticks}. Before it is added to the level. */
    void throwAt(TitanEntity from, int kind, double x, double y, double z, double toX, double toY, double toZ, int ticks) {
        this.titan = from;
        this.flight = ticks;
        this.entityData.set(DATA_KIND, kind);
        this.setPos(x, y, z);
        this.setDeltaMovement((toX - x) / ticks, (toY - y) / ticks + GRAVITY * (ticks + 1) * 0.5D, (toZ - z) / ticks);
    }

    private boolean shard() {
        return this.entityData.get(DATA_KIND) == SHARD;
    }

    @Override
    public void tick() {
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -GRAVITY, 0.0D));
        this.setPos(this.getX() + this.getDeltaMovement().x, this.getY() + this.getDeltaMovement().y,
                this.getZ() + this.getDeltaMovement().z);
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.titan == null || this.titan.isRemoved() || !level.hasChunkAt(this.blockPosition())) {
            this.discard();
            return;
        }
        if (this.tickCount >= this.flight || this.inGround(level) || this.tickCount > 3 && this.touches(level, 0.2D)) {
            this.burst(level);
        }
    }

    /** Only on the way down, so a stone lobbed off a titan under a cliff still clears the ledge. */
    private boolean inGround(ServerLevel level) {
        return this.getDeltaMovement().y < 0.0D
                && !level.getBlockState(this.blockPosition()).getCollisionShape(level, this.blockPosition()).isEmpty();
    }

    private boolean touches(ServerLevel level, double reach) {
        TitanEntity from = this.titan;
        return from != null && !level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach), from::isFoe).isEmpty();
    }

    private void burst(ServerLevel level) {
        boolean shard = this.shard();
        TitanEntity from = this.titan;
        if (from != null) {
            for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class,
                    this.getBoundingBox().inflate(shard ? 0.6D : 1.4D), from::isFoe)) {
                from.strike(level, foe, shard ? 0.4F : 0.8F);
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, (shard ? Blocks.PACKED_ICE : Blocks.STONE).defaultBlockState()),
                this.getX(), this.getY() + 0.3D, this.getZ(), shard ? 12 : 40, 0.4D, 0.2D, 0.4D, 0.1D);
        //? if >=26.4 {
        net.minecraft.sounds.SoundEvent crack = (shard ? SoundEvents.GLASS : SoundEvents.STONE).breakSound().orElseThrow().value();
        //?} else {
        /*net.minecraft.sounds.SoundEvent crack = shard ? SoundEvents.GLASS_BREAK : SoundEvents.STONE_BREAK;
        *///?}
        this.playSound(crack, shard ? 0.8F : 1.6F, shard ? 1.3F : 0.6F);
        this.discard();
    }

    @Override
    public ItemStack getItem() {
        return new ItemStack(this.shard() ? Items.PACKED_ICE : Items.STONE);
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }
    *///?}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_KIND, BOULDER);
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
