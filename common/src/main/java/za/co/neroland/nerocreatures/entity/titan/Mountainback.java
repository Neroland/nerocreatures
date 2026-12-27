package za.co.neroland.nerocreatures.entity.titan;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;

import za.co.neroland.nerocreatures.registry.ModEntities;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.sound.CreatureSound;
import za.co.neroland.nerocreatures.titan.TitanGround;
import za.co.neroland.nerocreatures.titan.TitanRules;
import za.co.neroland.nerocreatures.titan.TitanSpecies;

/**
 * <b>Mountainback</b>: a walking hill with crystals along its back and flanks.
 *
 * <ul>
 *   <li><b>Stomp.</b> It rears, dust jumps in a ring where the shock will run, then a shock ring races out
 *       along the ground. Jump over it. Afterwards it hunkers down, and its back crystals are in reach.</li>
 *   <li><b>Boulder shed.</b> It shakes, stones patter off its back, then boulders drop where its foes
 *       stood. They break on the ground and never place a block.</li>
 * </ul>
 */
public class Mountainback extends TitanEntity {

    private static final double RING_END = 18.0D;
    private static final double RING_SPEED = 0.8D;

    /** How far the shock ring has run; negative when none runs. */
    private double ring = -1.0D;
    private final Set<UUID> shaken = new HashSet<>();

    public Mountainback(EntityType<? extends Mountainback> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return titanAttributes(TitanSpecies.MOUNTAINBACK, 14.0D);
    }

    @Override
    public TitanSpecies species() {
        return TitanSpecies.MOUNTAINBACK;
    }

    @Override
    protected double fightingDistance() {
        return 8.0D;
    }

    @Override
    protected int chooseAttack(double distance, int phase, int roll) {
        if (distance <= 14.0D) {
            return roll < (phase == 0 ? 75 : 60) ? 0 : 1;
        }
        return distance <= 40.0D ? 1 : -1;
    }

    @Override
    protected boolean lowersAfter(int kind) {
        return kind == 0;
    }

    @Override
    protected void warn(ServerLevel level, int kind, int tick, int windup) {
        if (kind == 0) {
            if (tick % 2 == 0) {
                // The ring shows where the shock will run, tightening as the stomp comes down.
                double radius = 4.0D + 8.0D * (1.0D - (double) tick / windup);
                this.circle(level, radius, 14, 2);
            }
        } else if (tick % 3 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 7.0D, this.getZ(), 4, 2.5D, 0.5D, 2.5D, 0.01D);
            for (LivingEntity foe : this.foesWithin(level, 40.0D)) {
                level.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 0.1D, foe.getZ(), 6, 1.2D, 0.05D, 1.2D, 0.0D);
            }
        }
    }

    @Override
    protected void land(ServerLevel level, int kind) {
        ModSounds.MOUNTAINBACK_STOMP.play(this);
        if (kind == 0) {
            this.ring = 3.0D;
            this.shaken.clear();
            for (LivingEntity foe : this.foesWithin(level, 4.5D)) {
                if (foe.getY() < this.getY() + 5.0D) {
                    this.shaken.add(foe.getUUID());
                    this.strike(level, foe, 1.0F);
                    this.throwOff(foe, 0.9D);
                }
            }
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.ground() + 0.5D, this.getZ(), 6, 3.0D, 0.2D, 3.0D, 0.0D);
            return;
        }
        List<LivingEntity> foes = this.foesWithin(level, 40.0D);
        int stones = Math.min(10, foes.size() * (this.visuals().phase() + 2));
        for (int i = 0; i < stones; i++) {
            LivingEntity foe = foes.get(i % foes.size());
            double spread = i < foes.size() ? 0.6D : 4.0D;
            double x = foe.getX() + (this.random.nextDouble() - 0.5D) * 2.0D * spread;
            double z = foe.getZ() + (this.random.nextDouble() - 0.5D) * 2.0D * spread;
            TitanDebris stone = new TitanDebris(ModEntities.TITAN_DEBRIS.get(), level);
            stone.throwAt(this, TitanDebris.BOULDER, this.getX(), this.getY() + 8.0D, this.getZ(), x, foe.getY(), z, 26 + i * 2);
            level.addFreshEntity(stone);
        }
    }

    @Override
    protected void tickEffects(ServerLevel level) {
        if (this.ring < 0.0D) {
            return;
        }
        this.ring += RING_SPEED;
        this.circle(level, this.ring, (int) (this.ring * 3.0D), 3);
        for (LivingEntity foe : this.foesWithin(level, this.ring + 2.0D)) {
            double dx = foe.getX() - this.getX();
            double dz = foe.getZ() - this.getZ();
            int floor = TitanGround.surface(level, foe.getX(), foe.getZ());
            if (TitanRules.ringCatches(this.ring, Math.sqrt(dx * dx + dz * dz), foe.getY() - floor)
                    && this.shaken.add(foe.getUUID())) {
                this.strike(level, foe, 0.6F);
                this.throwOff(foe, 0.6D);
            }
        }
        if (this.ring >= RING_END) {
            this.ring = -1.0D;
        }
    }

    private void circle(ServerLevel level, double radius, int points, int grains) {
        double start = this.random.nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < points; i++) {
            double a = start + Math.PI * 2.0D * i / points;
            this.dust(level, this.getX() + Math.cos(a) * radius, this.getZ() + Math.sin(a) * radius, grains, 0.25D);
        }
    }

    private void throwOff(LivingEntity foe, double force) {
        double dx = foe.getX() - this.getX();
        double dz = foe.getZ() - this.getZ();
        double length = Math.max(0.5D, Math.sqrt(dx * dx + dz * dz));
        shove(foe, dx / length * force, 0.45D, dz / length * force);
    }

    @Override
    protected CreatureSound stepSound() {
        return ModSounds.MOUNTAINBACK_STEP;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.MOUNTAINBACK_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.MOUNTAINBACK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.MOUNTAINBACK_DEATH.get();
    }
}
