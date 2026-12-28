package za.co.neroland.nerocreatures.entity.titan;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.sound.CreatureSound;
import za.co.neroland.nerocreatures.titan.TitanRules;
import za.co.neroland.nerocreatures.titan.TitanSpecies;

/**
 * <b>Stiltstrider</b>: a small body on four legs as tall as a tower.
 *
 * <ul>
 *   <li><b>Leg sweep.</b> One leg draws back and the arc it will take smokes, then it sweeps everything in
 *       front of it aside. Step back, or run right under its belly.</li>
 *   <li><b>Dust curtain.</b> It stamps the ground into a cloud that hides it and slows whoever stays inside.
 *       It kneels in its own dust for a moment, and then its knees are in easy reach.</li>
 * </ul>
 */
public class Stiltstrider extends TitanEntity {

    private static final double SWEEP_INNER = 2.6D;
    private static final double SWEEP_OUTER = 9.5D;
    private static final double CURTAIN = 9.0D;
    private static final int CURTAIN_TICKS = 100;

    private int curtainTicks;
    private double curtainX;
    private double curtainZ;

    public Stiltstrider(EntityType<? extends Stiltstrider> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return titanAttributes(TitanSpecies.STILTSTRIDER, 12.0D);
    }

    @Override
    public TitanSpecies species() {
        return TitanSpecies.STILTSTRIDER;
    }

    @Override
    protected double fightingDistance() {
        return 5.0D;
    }

    @Override
    protected int chooseAttack(double distance, int phase, int roll) {
        if (distance > 12.0D) {
            return -1;
        }
        // Right underneath, the sweep passes overhead: it stamps instead.
        if (distance < SWEEP_INNER) {
            return 1;
        }
        return roll < 60 ? 0 : 1;
    }

    @Override
    protected boolean lowersAfter(int kind) {
        return kind == 1;
    }

    @Override
    protected void warn(ServerLevel level, int kind, int tick, int windup) {
        if (tick % 2 != 0) {
            return;
        }
        if (kind == 0) {
            for (int i = 0; i < 9; i++) {
                double a = Math.toRadians(-100.0D + 25.0D * i);
                double radius = SWEEP_OUTER - 1.0D - (i + tick) % 3 * 2.0D;
                double x = TitanRules.worldX(this.getX(), this.getYRot(), Math.cos(a) * radius, Math.sin(a) * radius);
                double z = TitanRules.worldZ(this.getZ(), this.getYRot(), Math.cos(a) * radius, Math.sin(a) * radius);
                this.dust(level, x, z, 3, 0.3D);
            }
        } else {
            for (int i = 0; i < 10; i++) {
                double a = this.random.nextDouble() * Math.PI * 2.0D;
                double radius = this.random.nextDouble() * CURTAIN;
                this.dust(level, this.getX() + Math.cos(a) * radius, this.getZ() + Math.sin(a) * radius, 4, 0.4D);
            }
        }
    }

    @Override
    protected void land(ServerLevel level, int kind) {
        ModSounds.STILTSTRIDER_SWEEP.play(this);
        if (kind == 1) {
            this.curtainTicks = CURTAIN_TICKS;
            this.curtainX = this.getX();
            this.curtainZ = this.getZ();
            for (LivingEntity foe : this.foesWithin(level, 5.0D)) {
                this.strike(level, foe, 0.5F);
            }
            return;
        }
        for (LivingEntity foe : this.foesWithin(level, SWEEP_OUTER)) {
            double dx = foe.getX() - this.getX();
            double dz = foe.getZ() - this.getZ();
            double forward = TitanRules.forwardOf(dx, dz, this.getYRot());
            double right = TitanRules.rightOf(dx, dz, this.getYRot());
            if (foe.getY() < this.getY() + 5.0D && TitanRules.sweepCatches(forward, right, SWEEP_INNER, SWEEP_OUTER)) {
                this.strike(level, foe, 1.0F);
                double length = Math.max(0.5D, Math.sqrt(dx * dx + dz * dz));
                shove(foe, dx / length * 1.3D, 0.5D, dz / length * 1.3D);
            }
        }
        for (int i = 0; i < 14; i++) {
            double a = Math.toRadians(-105.0D + 15.0D * i);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, TitanRules.worldX(this.getX(), this.getYRot(), Math.cos(a) * 7.0D, Math.sin(a) * 7.0D),
                    this.ground() + 1.2D, TitanRules.worldZ(this.getZ(), this.getYRot(), Math.cos(a) * 7.0D, Math.sin(a) * 7.0D),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void tickEffects(ServerLevel level) {
        if (this.curtainTicks <= 0) {
            return;
        }
        this.curtainTicks--;
        if (this.curtainTicks % 4 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.curtainX, this.ground() + 1.5D, this.curtainZ, 14,
                    CURTAIN * 0.45D, 1.0D, CURTAIN * 0.45D, 0.01D);
        }
        if (this.curtainTicks % 20 == 0) {
            for (LivingEntity foe : this.foesWithin(level, CURTAIN + 16.0D)) {
                double dx = foe.getX() - this.curtainX;
                double dz = foe.getZ() - this.curtainZ;
                if (dx * dx + dz * dz <= CURTAIN * CURTAIN && foe.getY() < this.ground() + 6.0D) {
                    //? if >=1.21.5 {
                    foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
                    //?} else {
                    /*foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
                    *///?}
                    if (this.visuals().phase() >= 1) {
                        foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0));
                    }
                }
            }
        }
    }

    @Override
    protected CreatureSound stepSound() {
        return ModSounds.STILTSTRIDER_STEP;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.STILTSTRIDER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.STILTSTRIDER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STILTSTRIDER_DEATH.get();
    }
}
