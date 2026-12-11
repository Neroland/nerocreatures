package za.co.neroland.nerocreatures.entity.mechanical;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
//? if >=1.21.5 {
import net.minecraft.world.entity.EntityReference;
//?}
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.data.CreatureOwnershipState;
import za.co.neroland.nerocreatures.data.OwnedCreature;
import za.co.neroland.nerocreatures.entity.ai.HoldAreaGoal;
import za.co.neroland.nerocreatures.entity.base.CreatureTier;
import za.co.neroland.nerocreatures.entity.base.NeroCreatureEntity;
import za.co.neroland.nerocreatures.entity.visual.VisualPose;
import za.co.neroland.nerocreatures.link.CreatureLinkEvents;
import za.co.neroland.nerocreatures.progression.CreatureMilestones;
import za.co.neroland.nerocreatures.registry.ModItems;
import za.co.neroland.nerocreatures.world.CreatureGriefing;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.registry.ModParticles;

/**
 * <b>Terraforming Drone</b> — the mod's one utility mob: an owned, deployed machine that tends the
 * patch of ground it was put down on.
 *
 * <p>It is the only creature in NeroCreatures that <b>never spawns naturally</b>. There is no spawn
 * rule, no spawn placement and no spawn egg; the only way one exists is a player placing a
 * {@code drone_shell} ({@code item/DroneShellItem}), which binds the drone to them and counts
 * against {@code maxDronesPerPlayer}. Shift-interacting with an empty hand hands the shell back and
 * removes the drone.
 *
 * <h2>The duty cycle, and why there is no energy buffer</h2>
 *
 * <p>Work happens on a <b>time-based duty cycle</b>: every {@value #DUTY_CYCLE_TICKS} ticks the
 * drone tries at most {@value #ATTEMPTS_PER_CYCLE} positions inside its work area and stops at the
 * first success. That is the whole power model, and it is a deliberate choice over Core's
 * {@code EnergyBuffer}:
 *
 * <ul>
 *   <li>Core's energy framework is <b>block-entity shaped</b> — {@code AbstractMachineBlockEntity},
 *       the {@code nerolandcore:energy} capability and {@code EnergyLookup} all address a block in a
 *       level. There is no cross-loader seam for exposing a capability on a <em>mob</em>, and
 *       inventing one here would put a NeroCreatures-specific loader surface in the one module that
 *       is supposed to stay loader-free.</li>
 *   <li>A charge that has to be topped up would make the drone a chore in a mod whose subject is
 *       creatures, not machines. The pacing that matters — "this is an assist, not a farm" — is
 *       already expressed by the cycle length.</li>
 * </ul>
 *
 * <p>If a future stage does want a real charge, the seam to add is a Core-side mob-capability
 * lookup, and this class's {@link #runDutyCycle} is the one method that would change.
 *
 * <h2>What it actually does</h2>
 *
 * <ul>
 *   <li><b>Planting assist</b> — one bone-meal-equivalent growth tick per cycle, on a random
 *       bonemealable block inside the work area. It consumes nothing: the drone is the reagent.</li>
 *   <li><b>Oxygen support</b> — {@link #runOxygenSupport} is an intentional no-op hook. NeroCreatures
 *       does not reference Nerospace or NeroAgriculture, in a manifest or in code; when the real
 *       integration lands it will arrive as Core threshold/link events, and this is where it will be
 *       answered.</li>
 * </ul>
 *
 * <p>It stays where it was put: a {@link HoldAreaGoal} walks it back whenever wandering takes it
 * outside the work radius, and it is persistent, so a deployed drone survives the chunk unloading.
 *
 * <p><b>Privacy (POPIA/GDPR).</b> The drone stores its owner's UUID in its own entity data — the same
 * thing vanilla does for a tamed animal, declared in {@code PRIVACY.md}. It stores no names and no
 * player position history; the work anchor is the drone's own position, not the player's. Nothing
 * here logs player identity.
 */
public class TerraformingDrone extends NeroCreatureEntity implements OwnableEntity {

    /** Ticks between work attempts. Five seconds: an assist, not a farm. */
    private static final int DUTY_CYCLE_TICKS = 100;

    /** Positions tried per cycle before giving up until the next one. */
    private static final int ATTEMPTS_PER_CYCLE = 6;

    /** Horizontal reach of the work area from the deploy anchor, in blocks. */
    private static final int WORK_RADIUS = 8;

    /** Vertical reach of the work area from the deploy anchor, in blocks. */
    private static final int WORK_HEIGHT = 3;

    /** How far the drone may wander from its anchor before it is walked back, in blocks. */
    private static final double LEASH_RADIUS = 10.0D;

    /** Ticks between pose checks and work-area outline draws. */
    private static final int VISUALS_INTERVAL_TICKS = 20;

    /** The owner must be this close (blocks) to see the work-area outline. */
    private static final double OUTLINE_VIEW_RANGE = 16.0D;

    /** Blocks between outline particles along each edge. */
    private static final int OUTLINE_STEP = 2;

    /** Where the drone was deployed. The centre of its work area, and its own position — not a player's. */
    @Nullable
    private BlockPos workAnchor;

    //? if >=1.21.5 {
    @Nullable
    private EntityReference<LivingEntity> owner;
    //?} else {
    /*// Before 1.21.5 there is no EntityReference; the owner is its plain UUID (same "Owner" save key and
    // int-array form, so a world upgraded to a newer line keeps its drones bound).
    @Nullable
    private UUID owner;
    *///?}

    private int dutyTicks;

    public TerraformingDrone(EntityType<? extends TerraformingDrone> type, Level level) {
        super(type, level, CreatureTier.LESSER);
    }

    /**
     * Deliberately feeble: a drone is a tool, and a tool that can be broken by the wildlife it is
     * working next to is part of the deal. It has an attack damage value only because every mob does
     * — it has no attack goal and no target goal, so it never uses it.
     */
    public static AttributeSupplier.Builder createAttributes() {
        return NeroCreatureEntity.createCreatureAttributes(CreatureTier.LESSER)
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new HoldAreaGoal(this, () -> this.workAnchor, LEASH_RADIUS, 1.0D,
                () -> this.workAnchor != null));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // No target selector at all: a terraforming drone has no quarrel with anything.
    }

    // --- deployment & ownership ---------------------------------------------

    /**
     * Binds a freshly created drone to the player who placed it and fixes its work area. Call before
     * adding the entity to the level; the caller ({@code item/DroneShellItem}) is also responsible
     * for the cap check and for indexing the drone in {@link CreatureOwnershipState}.
     */
    public void deployBy(Player player, BlockPos anchor) {
        // Explicit witness: the field is an owner reference to a LivingEntity, not to a Player.
        //? if >=1.21.9 {
        this.owner = EntityReference.<LivingEntity>of(player);
        //?} else if >=1.21.5 {
        /*this.owner = new EntityReference<LivingEntity>(player);
        *///?} else {
        /*this.owner = player.getUUID();
        *///?}
        this.workAnchor = anchor.immutable();
        this.setPersistenceRequired();
        CreatureMilestones.record(player, CreatureMilestones.FIRST_DEPLOY); // record gate, never a lock
        za.co.neroland.nerocreatures.bestiary.BestiaryProgress.noteTame(player, this); // Bestiary: deploying a drone studies it
    }

    //? if >=1.21.5 {
    @Override
    @Nullable
    public EntityReference<LivingEntity> getOwnerReference() {
        return this.owner;
    }
    //?} else {
    /*@Override
    @Nullable
    public UUID getOwnerUUID() {
        return this.owner;
    }
    *///?}

    /** The owner's game UUID, or {@code null} for an unbound drone. Never logged. */
    @Nullable
    public UUID ownerId() {
        //? if >=1.21.5 {
        return this.owner == null ? null : this.owner.getUUID();
        //?} else {
        /*return this.owner;
        *///?}
    }

    /** Whether this player deployed this drone. */
    public boolean isOwnedBy(Player player) {
        UUID id = this.ownerId();
        return id != null && id.equals(player.getUUID());
    }

    /** The centre of the work area, or {@code null} if the drone was never deployed. */
    @Nullable
    public BlockPos workAnchor() {
        return this.workAnchor;
    }

    /**
     * Drops this drone's row from the ownership index. Called when the drone stops existing, by
     * whichever route — recall, death, or the erasure hook.
     */
    public void unregisterOwnership(ServerLevel level) {
        UUID id = this.ownerId();
        if (id != null) {
            CreatureOwnershipState.get(level.getServer()).remove(id, this.getUUID());
        }
    }

    /** Hands the shell back and removes the drone. */
    public void recall(ServerLevel level) {
        this.recall(level, true);
    }

    /**
     * Recalls this drone for a POPIA/GDPR erasure (or Core's inactivity purge): the same as
     * {@link #recall(ServerLevel)}, but nothing is published to the former owner, because they are the
     * person being erased.
     */
    public void recallForErasure(ServerLevel level) {
        this.recall(level, false);
    }

    /**
     * {@link #recall(ServerLevel)} with control over the companion-app event. The load-time ownership
     * check passes {@code false}: the former owner was erased, so nothing may be published to them.
     */
    private void recall(ServerLevel level, boolean notifyOwner) {
        if (notifyOwner) {
            CreatureLinkEvents.petStateChanged(level, this.ownerId(), this, OwnedCreature.Kind.DRONE,
                    CreatureLinkEvents.STATE_RECALLED);
        }
        this.unregisterOwnership(level);
        this.spawnAtLocation(level, new ItemStack(ModItems.DRONE_SHELL.get()));
        level.sendParticles(ModParticles.STATIC_SPARK.get(), this.getX(), this.getY() + 0.5D, this.getZ(),
                8, 0.3D, 0.3D, 0.3D, 0.0D);
        level.playSound(null, this.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.NEUTRAL, 0.5F, 1.4F);
        this.discard();
    }

    // --- interaction --------------------------------------------------------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // A gallery display does nothing (a paddock mount may be ridden by a creative player).
        if (za.co.neroland.nerocreatures.gallery.GalleryDisplays.isDisplay(this)) {
            return za.co.neroland.nerocreatures.gallery.GalleryDisplays.interact(this, player, hand);
        }
        if (!this.isOwnedBy(player)) {
            // Somebody else's machine: let their click fall through to whatever they meant by it.
            return InteractionResult.PASS;
        }
        boolean recalling = player.isSecondaryUseActive() && player.getItemInHand(hand).isEmpty();
        if (!(this.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        if (recalling) {
            this.recall(level);
            return InteractionResult.SUCCESS_SERVER;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(
                    Component.translatable("message.nerocreatures.drone_status", WORK_RADIUS), true);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    // --- the duty cycle -----------------------------------------------------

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
        if (this.tickCount % VISUALS_INTERVAL_TICKS == 0) {
            this.updateWorkVisuals(level);
        }
        if (this.workAnchor == null || --this.dutyTicks > 0) {
            return;
        }
        this.dutyTicks = DUTY_CYCLE_TICKS;
        this.runDutyCycle(level);
    }

    /**
     * One work tick. Bounded by construction: at most {@value #ATTEMPTS_PER_CYCLE} block-state reads
     * and one growth call, once every {@value #DUTY_CYCLE_TICKS} ticks. It stops at the first
     * success, so a drone standing in a field of crops costs the same as one standing on bare rock.
     */
    private void runDutyCycle(ServerLevel level) {
        if (!Boolean.TRUE.equals(NeroCreaturesConfig.TERRAFORMING_DRONE_WORK.get())) {
            return;
        }
        this.runPlantingAssist(level);
        this.runOxygenSupport(level);
    }

    /**
     * Bone-meal-equivalent growth on one random block in the work area. Vanilla's
     * {@link BoneMealItem#growCrop} does all the "is this a valid target" work, including a data
     * pack's own bonemealable blocks, so the drone stays correct for content it has never heard of.
     * The stack it is handed is a throwaway — nothing is consumed from anyone's inventory.
     */
    private void runPlantingAssist(ServerLevel level) {
        BlockPos anchor = this.workAnchor;
        if (anchor == null) {
            return;
        }
        for (int attempt = 0; attempt < ATTEMPTS_PER_CYCLE; attempt++) {
            BlockPos target = anchor.offset(
                    this.random.nextInt(WORK_RADIUS * 2 + 1) - WORK_RADIUS,
                    this.random.nextInt(WORK_HEIGHT * 2 + 1) - WORK_HEIGHT,
                    this.random.nextInt(WORK_RADIUS * 2 + 1) - WORK_RADIUS);
            if (level.getBlockState(target).isAir()) {
                continue;
            }
            // Crop growth is a world change, so it goes through the shared gate (config
            // key, mobGriefing, loaded/in-border, the loader's place check, the owner's build right).
            if (!CreatureGriefing.mayAlter(level, this, target, NeroCreaturesConfig.TERRAFORMING_DRONE_WORK,
                    CreatureGriefing.Change.REPLACE)) {
                continue;
            }
            if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, target)) {
                level.playSound(null, target, SoundEvents.BONE_MEAL_USE, SoundSource.NEUTRAL, 0.4F, 1.2F);
                ModSounds.TERRAFORMING_DRONE_WORK.play(this);
                return;
            }
        }
    }

    /**
     * The work clip ({@code art/models/terraforming_drone.json}): {@code ability} (a 40-tick loop) is
     * held while the drone is deployed and allowed to work, {@code rest} (powered down, 20 ticks then
     * held) otherwise. And, for the owner of record only when they sneak nearby holding a drone shell,
     * a particle outline of the work area. The viewer is the drone's own owner, never a nearest player.
     */
    private void updateWorkVisuals(ServerLevel level) {
        boolean working = this.workAnchor != null
                && Boolean.TRUE.equals(NeroCreaturesConfig.TERRAFORMING_DRONE_WORK.get());
        this.visuals().holdPose(working ? VisualPose.ABILITY : VisualPose.REST);
        BlockPos anchor = this.workAnchor;
        UUID id = this.ownerId();
        if (anchor == null || id == null) {
            return;
        }
        Player owner = level.getPlayerByUUID(id);
        if (!(owner instanceof ServerPlayer viewer) || !viewer.isShiftKeyDown() || viewer.isSpectator()
                || this.distanceToSqr(viewer) > OUTLINE_VIEW_RANGE * OUTLINE_VIEW_RANGE
                || !(viewer.getMainHandItem().is(ModItems.DRONE_SHELL.get())
                        || viewer.getOffhandItem().is(ModItems.DRONE_SHELL.get()))) {
            return;
        }
        double y = anchor.getY() + 1.1D;
        for (int d = -WORK_RADIUS; d <= WORK_RADIUS; d += OUTLINE_STEP) {
            this.outlinePoint(level, anchor.getX() + d, y, anchor.getZ() - WORK_RADIUS);
            this.outlinePoint(level, anchor.getX() + d, y, anchor.getZ() + WORK_RADIUS);
            this.outlinePoint(level, anchor.getX() - WORK_RADIUS, y, anchor.getZ() + d);
            this.outlinePoint(level, anchor.getX() + WORK_RADIUS, y, anchor.getZ() + d);
        }
    }

    private void outlinePoint(ServerLevel level, double x, double y, double z) {
        level.sendParticles(ModParticles.BLOOM_MOTE.get(), x + 0.5D, y, z + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    /**
     * Life-support assist — <b>intentionally a no-op today</b>, and the hook point for when it is
     * not.
     *
     * <p>Making a sealed volume breathable is Nerospace's model, and fertility beyond bone meal is
     * NeroAgriculture's; NeroCreatures references neither, in any manifest or in any import. The
     * integration this method will eventually carry arrives the reflection-free way — a Core
     * threshold or link event that a planet mod raises and this drone answers — so the method exists
     * now, with its call site wired, and does nothing until there is something to call.
     */
    @SuppressWarnings("unused") // level is the parameter the real implementation will need
    private void runOxygenSupport(ServerLevel level) {
        // Deliberately empty. See the Javadoc above before filling it in.
    }

    // --- lifecycle ----------------------------------------------------------

    /**
     * The load-time half of erasure, the same rule as pets: a drone whose erasure the
     * ownership index positively recorded is recalled silently (its shell drops where it stands, as
     * erasure does for a loaded drone); any other missing row is re-added, so no drone is lost to an
     * index gap.
     */
    @Override
    protected void onFirstServerTick(ServerLevel level) {
        UUID id = this.ownerId();
        if (id == null) {
            return;
        }
        CreatureOwnershipState state = CreatureOwnershipState.get(level.getServer());
        switch (state.loadVerdict(id, this.getUUID())) {
            case INDEXED -> {
            }
            case REINDEX -> state.add(id, OwnedCreature.of(this, OwnedCreature.Kind.DRONE));
            case RELEASE -> {
                state.creatureFreed(this.getUUID());
                this.recall(level, false);
            }
        }
    }

    /** A deployed drone belongs to somebody and must still be there when they come back. */
    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || this.workAnchor != null;
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel level) {
            // Before unregistering: the event needs the owner the row still points at.
            CreatureLinkEvents.petDied(level, this.ownerId(), this, OwnedCreature.Kind.DRONE);
            this.unregisterOwnership(level);
        }
        super.die(source);
    }

    /** A machine: the effects that only make sense against something alive do not apply. */
    //? if >=26.4 {
    // 26.4 made canBeAffected final; addEffect and forceAddEffect are the remaining ways in.
    @Override
    public boolean addEffect(MobEffectInstance effect, net.minecraft.world.entity.Entity source) {
        return !immuneTo(effect) && super.addEffect(effect, source);
    }

    @Override
    public void forceAddEffect(MobEffectInstance effect, net.minecraft.world.entity.Entity source) {
        if (!immuneTo(effect)) {
            super.forceAddEffect(effect, source);
        }
    }

    private static boolean immuneTo(MobEffectInstance effect) {
        return effect.getEffect().is(MobEffects.POISON)
                || effect.getEffect().is(MobEffects.WITHER)
                || effect.getEffect().is(MobEffects.HUNGER);
    }
    //?} else {
    /*@Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (effect.getEffect().is(MobEffects.POISON)
                || effect.getEffect().is(MobEffects.WITHER)
                || effect.getEffect().is(MobEffects.HUNGER)) {
            return false;
        }
        return super.canBeAffected(effect);
    }
    *///?}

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
        if (this.owner != null) {
            //? if >=1.21.6 {
            this.owner.store(output, "Owner");
            //?} else if >=1.21.5 {
            /*this.owner.store(output.tag(), "Owner");
            *///?} else {
            /*output.store("Owner", net.minecraft.core.UUIDUtil.CODEC, this.owner);
            *///?}
        }
        if (this.workAnchor != null) {
            output.putInt("AnchorX", this.workAnchor.getX());
            output.putInt("AnchorY", this.workAnchor.getY());
            output.putInt("AnchorZ", this.workAnchor.getZ());
        }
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
        //? if >=1.21.6 {
        this.owner = EntityReference.read(input, "Owner");
        if (input.getInt("AnchorX").isPresent()) {
        //?} else if >=1.21.5 {
        /*this.owner = EntityReference.read(input.tag(), "Owner");
        if (input.tag().contains("AnchorX")) {
        *///?} else {
        /*this.owner = input.read("Owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
        if (input.tag().contains("AnchorX")) {
        *///?}
            this.workAnchor = new BlockPos(input.getIntOr("AnchorX", 0), input.getIntOr("AnchorY", 0),
                    input.getIntOr("AnchorZ", 0));
        }
    }

    // --- sounds -------------------------------------------------------------
    // Mapped vanilla events; NeroCreatures ships no audio of its own.

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TERRAFORMING_DRONE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.TERRAFORMING_DRONE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TERRAFORMING_DRONE_DEATH.get();
    }
}
