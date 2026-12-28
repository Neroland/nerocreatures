package za.co.neroland.nerocreatures.entity.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocreatures.boss.BossController;
import za.co.neroland.nerocreatures.boss.BossGoals;
import za.co.neroland.nerocreatures.boss.BossSpawns;
import za.co.neroland.nerocreatures.entity.base.CreatureTier;
import za.co.neroland.nerocreatures.entity.base.NeroCreatureEntity;
import za.co.neroland.nerocreatures.sound.CreatureSound;
import za.co.neroland.nerocreatures.world.CreatureOwners;

/**
 * Shared base for every NeroCreatures boss. It owns the plumbing between a
 * {@link BossController} and the vanilla entity lifecycle, so a concrete boss only has to describe
 * its phases, its goals and its numbers.
 *
 * <p>What a boss inherits from here:
 *
 * <ul>
 *   <li><b>The controller is wired to the lifecycle.</b> {@code finalizeSpawn} starts the fight and
 *       captures the arena anchor, {@code customServerAiStep} ticks the phase machine and the leash,
 *       {@code hurtServer} feeds contribution, {@code die} pays it out and publishes the defeat, and
 *       {@code remove} takes the boss bar off everyone's screen.</li>
 *   <li><b>A boss never despawns.</b> {@link #requiresCustomPersistence()} is always {@code true}.
 *       A boss that quietly vanished while the player went for better gear would be worse than no
 *       boss at all. The counterweight is that natural boss spawns are gated hard — see
 *       {@link BossSpawns}.</li>
 *   <li><b>A boss stays in its arena.</b> It never uses a portal and never rides anything (a
 *       minecart or boat would switch off its movement and attacks), so it cannot be carried
 *       to another dimension or into a trap.</li>
 *   <li><b>Only a player's damage counts.</b> See {@link BossDamageRules}: lava, suffocation,
 *       falls, cacti and other mobs do nothing, so a boss cannot be killed at no risk.</li>
 *   <li><b>Contribution is attributed honestly.</b> Damage is recorded only for what actually landed
 *       (clamped to the health the boss had), so overkill on the last hit cannot buy a share.</li>
 * </ul>
 *
 * <p>Everything is server-authoritative. The only thing a client is told about a boss beyond
 * ordinary entity sync is the boss bar, which vanilla owns. No player identity is stored on the
 * entity (POPIA/GDPR) — the fight id saved in entity data is a random per-fight id, not a person.
 */
public abstract class NeroBossEntity extends NeroCreatureEntity implements Enemy, BossGoals {

    /** The phase machine, bar, arena and contribution wiring for this boss. */
    protected final BossController controller;

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring; see createController
    protected NeroBossEntity(EntityType<? extends NeroBossEntity> type, Level level, CreatureTier tier) {
        super(type, level, tier);
        this.controller = this.createController();
    }

    /**
     * Builds this boss's controller. Called from the constructor, so an implementation must only use
     * {@code this} as an identity — the subclass's own fields are not initialised yet. In practice
     * that is not a constraint: a {@link za.co.neroland.nerocreatures.boss.BossPhase} builds its
     * goals through a factory that runs later, when the phase is entered.
     */
    protected abstract BossController createController();

    /** This boss's controller — the read surface for commands, the link module and rewards. */
    public BossController bossController() {
        return this.controller;
    }

    // --- BossGoals: the controller's only reach into this entity's goal selector ---

    @Override
    public void addPhaseGoal(int priority, Goal goal) {
        this.goalSelector.addGoal(priority, goal);
    }

    @Override
    public void removePhaseGoal(Goal goal) {
        this.goalSelector.removeGoal(goal);
    }

    // --- lifecycle ----------------------------------------------------------

    /**
     * Starts the fight. The arena is anchored wherever the boss arrived — the sweep's chosen
     * position for a natural spawn, the summon position for a summoned one.
     */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason spawnReason, SpawnGroupData groupData) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
        ServerLevel serverLevel = level.getLevel();
        this.controller.onSpawn(serverLevel, this.blockPosition());
        BossSpawns.noteBossPresent(serverLevel);
        return result;
    }

    //? if >=1.21.2 {
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
    //?} else {
    /*@Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // Server-side only, so the level is always a ServerLevel here.
        ServerLevel level = (ServerLevel) this.level();
    *///?}
        if (this.isPassenger()) {
            // Forced onto a vehicle (a command can skip canRide): step straight off again.
            this.stopRiding();
        }
        this.controller.tick(level);
    }

    /**
     * Records what actually landed. The clamp matters: without it the killing blow would be recorded
     * at its raw value, so one big hit on a boss already at 1 health would outweigh the whole fight.
     */
    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*// Before 1.21.2 damage arrives through hurt(..) on both sides; the client half is left to vanilla.
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
    *///?}
        if (!BossDamageRules.accepts(playerBehind(source), source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))) {
            return false;
        }
        float before = this.getHealth();
        this.healthBeforeHit = before;
        boolean hurt = super.hurtServer(level, source, amount);
        this.healthBeforeHit = 0.0F;
        if (hurt) {
            this.controller.recordDamage(level, source, Math.min(before, before - this.getHealth()));
        }
        return hurt;
    }

    /** Health when the hit being worked out arrived; 0 outside a hit. */
    private float healthBeforeHit;

    /** A player, or something a player owns, caused this damage. */
    private static boolean playerBehind(DamageSource source) {
        Entity attacker = source.getEntity();
        return attacker instanceof Player || CreatureOwners.ownerUuid(attacker) != null;
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel level) {
            // The killing blow is still inside hurt(..): write it down before the shares are worked out.
            this.controller.recordDamage(level, cause, this.healthBeforeHit);
            this.controller.onDeath(level);
            BossSpawns.noteBossGone(level);
        }
    }

    /**
     * Takes the bar away whenever the boss leaves the world — killed, unloaded, {@code /kill}ed.
     * An unloaded boss keeps its fight (it is still out there and its chunk will come back); a
     * discarded one does not.
     */
    @Override
    public void remove(Entity.RemovalReason reason) {
        boolean keepContribution = reason == Entity.RemovalReason.UNLOADED_TO_CHUNK
                || reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER
                || reason == Entity.RemovalReason.CHANGED_DIMENSION;
        this.controller.onRemoved(keepContribution);
        super.remove(reason);
    }

    /** A boss is never a despawn candidate. */
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    /** A boss is not something a crowd of mobs (or a boat) can shove out of its own arena. */
    @Override
    public boolean isPushable() {
        return false;
    }

    /** A boss never rides: a minecart or boat would carry it out of its arena and stop its attacks. */
    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    /** A boss never uses a portal: its arena, bar and fight belong to this dimension. */
    //? if >=1.21 {
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
    //?} else {
    /*@Override
    public boolean canChangeDimensions() {
    *///?}
        return false;
    }

    // --- persistence --------------------------------------------------------

    //? if >=1.21.6 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
    //?} else {
    /*@Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag nbt) {
        super.addAdditionalSaveData(nbt);
        ValueOutput output = ValueOutput.of(nbt, this.registryAccess());
    *///?}
        this.controller.save(output);
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
    //?} else {
    /*@Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag nbt) {
        super.readAdditionalSaveData(nbt);
        ValueInput input = ValueInput.of(nbt, this.registryAccess());
    *///?}
        this.controller.load(input);
        za.co.neroland.nerocreatures.gallery.MenagerieBuilder.restorePose(this);
    }

    /** The arena centre this boss belongs to, or {@code null} before its fight starts. */
    public BlockPos arenaAnchor() {
        return this.controller.anchor();
    }

    /** The stinger played when an altar (or another mod) summons this boss; {@code null} for none. */
    @Nullable
    public CreatureSound summonSound() {
        return null;
    }
}
