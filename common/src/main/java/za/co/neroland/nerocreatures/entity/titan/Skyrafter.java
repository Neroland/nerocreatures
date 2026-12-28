package za.co.neroland.nerocreatures.entity.titan;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocreatures.registry.ModEntities;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.sound.CreatureSound;
import za.co.neroland.nerocreatures.titan.TitanRules;
import za.co.neroland.nerocreatures.titan.TitanSpecies;

/**
 * <b>Skyrafter</b>: a raft of sails that drifts over the coldest worlds.
 *
 * <ul>
 *   <li><b>Gust.</b> It gathers its sails, wind streams towards it, then a gust sweeps a wide cone ahead and
 *       carries off whoever stands in it. Get beside it.</li>
 *   <li><b>Ice shards.</b> Frost gathers under its belly, then shards rain at its foes one after another.</li>
 *   <li>After either it dips low over the ground, sails in reach. With every sail torn it glides down and
 *       never flies again in this fight.</li>
 * </ul>
 */
public class Skyrafter extends TitanEntity {

    private static final double GUST = 26.0D;

    private int volley;

    public Skyrafter(EntityType<? extends Skyrafter> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return titanAttributes(TitanSpecies.SKYRAFTER, 10.0D);
    }

    @Override
    public TitanSpecies species() {
        return TitanSpecies.SKYRAFTER;
    }

    @Override
    protected double fightingDistance() {
        return 9.0D;
    }

    @Override
    protected int chooseAttack(double distance, int phase, int roll) {
        if (distance <= 18.0D && roll < 50) {
            return 0;
        }
        return distance <= 40.0D ? 1 : -1;
    }

    @Override
    protected boolean lowersAfter(int kind) {
        return true;
    }

    @Override
    protected void warn(ServerLevel level, int kind, int tick, int windup) {
        if (tick % 2 != 0) {
            return;
        }
        if (kind == 0) {
            for (int i = 0; i < 10; i++) {
                double forward = 4.0D + this.random.nextDouble() * (GUST - 6.0D);
                double right = (this.random.nextDouble() - 0.5D) * (6.0D + forward * 0.9D);
                double x = TitanRules.worldX(this.getX(), this.getYRot(), forward, right);
                double z = TitanRules.worldZ(this.getZ(), this.getYRot(), forward, right);
                level.sendParticles(ParticleTypes.CLOUD, x, this.ground() + 0.6D, z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
            }
        } else {
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() - 0.5D, this.getZ(), 14, 3.0D, 0.3D, 3.0D, 0.02D);
        }
    }

    @Override
    protected void land(ServerLevel level, int kind) {
        if (kind == 1) {
            this.volley = 6 + this.visuals().phase() * 4;
            return;
        }
        ModSounds.SKYRAFTER_GUST.play(this);
        float r = (float) Math.toRadians(this.getYRot());
        double ax = -Math.sin(r);
        double az = Math.cos(r);
        for (LivingEntity foe : this.foesWithin(level, GUST + 4.0D)) {
            double dx = foe.getX() - this.getX();
            double dz = foe.getZ() - this.getZ();
            if (TitanRules.gustCatches(TitanRules.forwardOf(dx, dz, this.getYRot()), TitanRules.rightOf(dx, dz, this.getYRot()), GUST)) {
                this.strike(level, foe, 0.5F);
                shove(foe, ax * 1.8D, 0.55D, az * 1.8D);
            }
        }
        for (int i = 0; i < 30; i++) {
            double forward = 2.0D + this.random.nextDouble() * GUST;
            double right = (this.random.nextDouble() - 0.5D) * (6.0D + forward * 0.9D);
            // Count 0: the offsets are the particle's own speed, so the cloud streams away with the wind.
            level.sendParticles(ParticleTypes.CLOUD, TitanRules.worldX(this.getX(), this.getYRot(), forward, right),
                    this.ground() + 0.5D + this.random.nextDouble() * 2.0D, TitanRules.worldZ(this.getZ(), this.getYRot(), forward, right),
                    0, ax, 0.05D, az, 1.2D);
        }
    }

    @Override
    protected void tickEffects(ServerLevel level) {
        if (this.volley <= 0 || this.tickCount % 3 != 0) {
            return;
        }
        this.volley--;
        List<LivingEntity> foes = this.foesWithin(level, 44.0D);
        if (foes.isEmpty()) {
            this.volley = 0;
            return;
        }
        LivingEntity foe = foes.get(this.volley % foes.size());
        // Aimed a little ahead of somebody running, with enough spread that a sidestep helps.
        Vec3 lead = foe.getDeltaMovement().scale(6.0D);
        double x = foe.getX() + lead.x + (this.random.nextDouble() - 0.5D) * 2.4D;
        double z = foe.getZ() + lead.z + (this.random.nextDouble() - 0.5D) * 2.4D;
        TitanDebris shard = new TitanDebris(ModEntities.TITAN_DEBRIS.get(), level);
        shard.throwAt(this, TitanDebris.SHARD, this.getX(), this.getY() + 1.0D, this.getZ(), x, foe.getY() + 0.4D, z, 16);
        level.addFreshEntity(shard);
    }

    @Override
    protected void staggered(ServerLevel level) {
        this.volley = 0;
        ModSounds.SKYRAFTER_FALL.play(this);
    }

    @Override
    protected CreatureSound stepSound() {
        return ModSounds.SKYRAFTER_AMBIENT;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.SKYRAFTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.SKYRAFTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SKYRAFTER_DEATH.get();
    }
}
