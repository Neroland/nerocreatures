package za.co.neroland.nerocreatures.entity.titan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocreatures.entity.boss.BossDamageRules;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.entity.base.CreatureTier;
import za.co.neroland.nerocreatures.entity.base.NeroCreatureEntity;
import za.co.neroland.nerocreatures.entity.visual.VisualPose;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.registry.ModEntities;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.sound.CreatureSound;
import za.co.neroland.nerocreatures.titan.TitanGround;
import za.co.neroland.nerocreatures.titan.TitanLedger;
import za.co.neroland.nerocreatures.titan.TitanRules;
import za.co.neroland.nerocreatures.titan.TitanSpecies;
import za.co.neroland.nerocreatures.titan.Titans;
import za.co.neroland.nerocreatures.world.CreatureOwners;

/**
 * What the three titans share: walking over the land, weak points, anger and the rhythm of a fight.
 *
 * <h2>Moving</h2>
 *
 * <p>Too big for vanilla's collision and pathfinding, so it uses neither. It turns slowly, goes where it
 * faces and rides the smoothed height of the loaded ground below ({@link TitanGround}); a few points ahead
 * are looked at twice a second, and sea, cliffs, protected land, the world's edge or an unloaded chunk turn
 * it away. It never touches a block. The walk cycle runs on the distance covered ({@link #gait}), so feet do
 * not slide.
 *
 * <h2>Body and weak points</h2>
 *
 * <p>The book ({@link Titans}) owns the titan; this entity is its body and is <b>never saved</b>. It carries
 * a few helper entities ({@link TitanWeakPoint}) that can be hit like any mob on every loader and pass the
 * hit on. While a weak point holds, the body takes a fifth of a hit. All broken: it staggers, and from then
 * on the body is worth hitting. Which are broken is synced in the creature visuals.
 *
 * <h2>Fighting</h2>
 *
 * <p>Peaceful until a player (or a pet) hurts it, then angry at exactly those, for half a minute after the
 * last hit. A big attack always warns for more than a second first, and leaves the titan low for a while,
 * when its high parts are in reach. Bystanders are never hurt.
 */
public abstract class TitanEntity extends NeroCreatureEntity {

    private static final int LOOK_EVERY = 10;
    private static final int GROUND_EVERY = 4;
    /** How long the attack and stumble clips run at most. */
    private static final int POSE_TICKS = 64;
    /** Weak point numbers from here on are hull, which only passes hits on. */
    static final int HULL = 8;

    private final Map<UUID, Integer> foes = new HashMap<>();
    private final List<TitanWeakPoint> parts = new ArrayList<>();
    private final float[] weakHealth = new float[HULL];
    private final int[] weakGrace = new int[HULL];

    /** The way it wants to go. */
    private float wantedYaw;
    private double pace;
    private double groundY = Double.NaN;
    private double walked;
    private int pauseTicks;
    private int stuckTicks;

    private int attackKind = -1;
    private int attackTicks;
    private int attackWindup;
    private int cooldown = 60;
    private int lowTicks;
    private int staggerTicks;
    private int phase;
    private long lastFight = Long.MIN_VALUE / 2;
    /** Health when the hit being worked out arrived; 0 outside a hit. */
    private float healthBeforeHit;

    // Client side: the walk cycle.
    private double gait;
    private double gaitOld;
    private float gaitAmount;
    private float gaitAmountOld;

    protected TitanEntity(EntityType<? extends TitanEntity> type, Level level) {
        super(type, level, CreatureTier.APEX);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.wantedYaw = this.getYRot();
    }

    static AttributeSupplier.Builder titanAttributes(TitanSpecies species, double damage) {
        return NeroCreatureEntity.createCreatureAttributes(CreatureTier.APEX)
                .add(Attributes.MAX_HEALTH, species.maxHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.1D)
                .add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    /** Which titan this is. Constant per class: it is asked while the entity is still being built. */
    public abstract TitanSpecies species();

    /** Picks an attack for this foe, or -1 to keep walking. */
    protected abstract int chooseAttack(double distance, int phase, int roll);

    /** Every tick of the warning. */
    protected abstract void warn(ServerLevel level, int kind, int tick, int windup);

    /** The attack lands. */
    protected abstract void land(ServerLevel level, int kind);

    /** Whether this attack leaves it low. */
    protected abstract boolean lowersAfter(int kind);

    /** Things that outlast the attack itself (a ring still running). */
    protected void tickEffects(ServerLevel level) {
    }

    /** Played with each footfall; a flyer never asks for it. */
    protected abstract CreatureSound stepSound();

    /** How near it wants to be to a foe. */
    protected abstract double fightingDistance();

    // --- the book ------------------------------------------------------------------------

    /** Becomes the body of a titan from the book. Before it is added to the level. */
    public void takeOn(TitanLedger.Titan titan, int ground) {
        this.wantedYaw = titan.heading();
        this.face(titan.heading());
        this.groundY = ground;
        this.setPos(titan.x(), ground + species().cruise() * (allBroken(titan.broken()) ? 0.0D : 1.0D), titan.z());
        this.scaleHealth();
        this.setHealth((float) (this.getMaxHealth() * titan.health()));
        this.phase = TitanRules.phase(titan.health());
        this.visuals().setPhase(this.phase);
        this.visuals().setBrokenMask(titan.broken());
        this.lastFight = titan.lastFight();
        this.fillWeakPoints();
    }

    private void scaleHealth() {
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(species().maxHealth() * NeroCreaturesConfig.BOSS_HP_MULTIPLIER.get());
        }
    }

    private void fillWeakPoints() {
        java.util.Arrays.fill(this.weakHealth, TitanRules.weakPointHealth(this.getMaxHealth()));
    }

    /** What the book should say now. */
    public TitanLedger.Titan record(TitanLedger.Titan old) {
        return new TitanLedger.Titan(species(), this.getX(), this.getZ(), this.getYRot(),
                this.getHealth() / this.getMaxHealth(), this.visuals().brokenMask(), Math.max(old.lastFight(), this.lastFight));
    }

    @Override
    protected void onFirstServerTick(ServerLevel level) {
        super.onFirstServerTick(level);
        if (GalleryDisplays.isDisplay(this)) {
            za.co.neroland.nerocreatures.gallery.MenagerieBuilder.restorePose(this);
            return;
        }
        boolean stranger = Double.isNaN(this.groundY);
        if (!Titans.adopt(level, this)) {
            this.discard();
        } else if (stranger) {
            this.scaleHealth();
            this.setHealth(this.getMaxHealth());
            this.fillWeakPoints();
            this.wantedYaw = this.getYRot();
        }
    }

    /** Only a gallery display is ever written with its chunk. A living titan is in the book. */
    @Override
    public boolean shouldBeSaved() {
        return GalleryDisplays.isDisplay(this) && super.shouldBeSaved();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.level() instanceof ServerLevel level) {
            for (TitanWeakPoint part : this.parts) {
                part.discard();
            }
            this.parts.clear();
            Titans.left(level, this);
        }
        super.remove(reason);
    }

    // --- the server's tick -------------------------------------------------------------------

    //? if >=1.21.2 {
    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
    //?} else {
    /*@Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
    *///?}
        if (GalleryDisplays.isDisplay(this) || !this.isAlive()) {
            return;
        }
        this.setDeltaMovement(Vec3.ZERO);
        this.foes.values().removeIf(until -> until < this.tickCount);
        this.sampleGround(level);
        this.tickEffects(level);
        LivingEntity foe = this.nearestFoe(level);
        if (this.staggerTicks > 0) {
            this.pace = 0.0D;
            this.staggerTicks--;
        } else if (this.attackKind >= 0) {
            this.pace = 0.0D;
            this.tickAttack(level, foe);
        } else if (this.lowTicks > 0) {
            this.lowTicks--;
            this.pace = 0.0D;
        } else if (foe != null) {
            this.fight(level, foe);
        } else {
            this.roam(level);
        }
        if (species().flies() && this.attackKind < 0 && this.allBroken(this.visuals().brokenMask())
                && this.visuals().pose() != VisualPose.REST && this.tickCount % 20 == 0) {
            // Grounded for good: it lies there again after every attack.
            this.visuals().holdPose(VisualPose.REST);
        }
        this.move(level);
        this.carryParts(level);
        if (this.tickCount % 20 == 0) {
            this.rest(level);
        }
    }

    private void sampleGround(ServerLevel level) {
        if (this.tickCount % GROUND_EVERY != 0 && !Double.isNaN(this.groundY)) {
            return;
        }
        double half = species().boxWidth() * 0.5D;
        double sum = 0.0D;
        int seen = 0;
        for (int i = 0; i < 5; i++) {
            double forward = i == 4 ? 0.0D : (i & 1) == 0 ? half : -half;
            double right = i == 4 ? 0.0D : (i & 2) == 0 ? half : -half;
            int height = TitanGround.surface(level, TitanRules.worldX(this.getX(), this.getYRot(), forward, right),
                    TitanRules.worldZ(this.getZ(), this.getYRot(), forward, right));
            if (height != TitanGround.UNKNOWN) {
                sum += height;
                seen++;
            }
        }
        if (seen > 0) {
            this.groundY = sum / seen;
        } else if (Double.isNaN(this.groundY)) {
            this.groundY = this.getY();
        }
    }

    /** The height the body should be at right now. */
    private double wantedY() {
        boolean low = this.lowTicks > 0 || this.staggerTicks > 0;
        double up = allBroken(this.visuals().brokenMask()) ? 0.0D : species().cruise();
        if (low) {
            up = species().cruise() - species().crouch();
        }
        return this.groundY + up;
    }

    private void move(ServerLevel level) {
        double speed = this.pace;
        this.face(TitanRules.turn(this.getYRot(), this.wantedYaw, this.staggerTicks > 0 ? 0.0F : 1.0F + (float) species().speed() * 8.0F));
        double x = this.getX();
        double z = this.getZ();
        if (speed > 0.0D) {
            x = TitanRules.worldX(x, this.getYRot(), speed, 0.0D);
            z = TitanRules.worldZ(z, this.getYRot(), speed, 0.0D);
            this.walked += speed;
            if (this.walked >= species().stride() * 0.5D) {
                this.walked = 0.0D;
                this.footfall(level);
            }
        }
        this.setPos(x, TitanRules.followHeight(this.getY(), this.wantedY()), z);
    }

    private void face(float yaw) {
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private void footfall(ServerLevel level) {
        if (species().flies()) {
            return;
        }
        this.stepSound().play(this);
        double side = species().boxWidth() * 0.5D;
        for (int i = -1; i <= 1; i += 2) {
            this.dust(level, TitanRules.worldX(this.getX(), this.getYRot(), side * i, side * i),
                    TitanRules.worldZ(this.getZ(), this.getYRot(), side * i, side * i), 8, 0.8D);
        }
    }

    /** Peaceful: long straight walks, slow turns, a rest now and then. */
    private void roam(ServerLevel level) {
        if (this.pauseTicks > 0) {
            this.pauseTicks--;
            this.pace = 0.0D;
            return;
        }
        this.pace = approach(this.pace, species().speed());
        if (this.tickCount % LOOK_EVERY != 0) {
            return;
        }
        if (this.random.nextInt(120) == 0) {
            this.pauseTicks = 100 + this.random.nextInt(160);
        } else if (this.random.nextInt(12) == 0) {
            this.wantedYaw = TitanRules.wrap(this.wantedYaw + (this.random.nextFloat() - 0.5F) * 50.0F);
        }
        if (!this.open(level, this.wantedYaw)) {
            this.pace = 0.0D;
            int side = this.random.nextBoolean() ? 1 : -1;
            for (int i = 0; i < TitanRules.DETOURS; i++) {
                float way = TitanRules.wrap(this.wantedYaw + TitanRules.detour(i, side));
                if (this.open(level, way)) {
                    this.wantedYaw = way;
                    return;
                }
            }
            // Closed in for now (usually by chunks that are not loaded): wait and look again.
            this.pauseTicks = 60;
        } else if (!this.open(level, this.getYRot())) {
            // Still turning towards the open way: turn on the spot instead of walking the old one.
            this.pace = 0.0D;
        }
    }

    /** Whether the land this way is open: two points ahead of the body and one at each side of it. */
    private boolean open(ServerLevel level, float yaw) {
        double reach = species().boxWidth() * 0.5D;
        int step = species().flies() ? 48 : 9;
        return !this.blocked(level, yaw, reach + 4.0D, 0.0D, step) && !this.blocked(level, yaw, reach + 12.0D, 0.0D, step + 4)
                && !this.blocked(level, yaw, reach + 3.0D, reach, step) && !this.blocked(level, yaw, reach + 3.0D, -reach, step);
    }

    private boolean blocked(ServerLevel level, float yaw, double forward, double right, int step) {
        return TitanGround.blocked(level, TitanRules.worldX(this.getX(), yaw, forward, right),
                TitanRules.worldZ(this.getZ(), yaw, forward, right), this.groundY, step);
    }

    private static double approach(double now, double wanted) {
        return now < wanted ? Math.min(wanted, now + 0.004D) : Math.max(wanted, now - 0.01D);
    }

    // --- fighting -------------------------------------------------------------------------------

    private void fight(ServerLevel level, LivingEntity foe) {
        this.pauseTicks = 0;
        double dx = foe.getX() - this.getX();
        double dz = foe.getZ() - this.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > 1.5D) {
            this.wantedYaw = TitanRules.headingTo(dx, dz);
        }
        boolean far = distance > this.fightingDistance();
        if (this.tickCount % LOOK_EVERY == 0) {
            this.stuckTicks = far && !this.open(level, this.getYRot()) ? LOOK_EVERY : 0;
        }
        this.pace = far && this.stuckTicks == 0 ? approach(this.pace, species().chaseSpeed()) : 0.0D;
        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }
        int kind = this.chooseAttack(distance, this.phase, this.random.nextInt(100));
        if (kind >= 0) {
            this.attackKind = kind;
            this.attackTicks = 0;
            this.attackWindup = TitanRules.windup(this.phase);
        }
    }

    private void tickAttack(ServerLevel level, @Nullable LivingEntity foe) {
        this.attackTicks++;
        // The clip starts so that its blow falls on the tick the attack lands.
        if (this.attackTicks == Math.max(1, this.attackWindup - species().telegraph())) {
            this.visuals().playPose(VisualPose.ABILITY, POSE_TICKS);
        }
        if (this.attackTicks < this.attackWindup) {
            if (foe != null && this.attackTicks < this.attackWindup / 2) {
                this.wantedYaw = TitanRules.headingTo(foe.getX() - this.getX(), foe.getZ() - this.getZ());
            } else {
                this.wantedYaw = this.getYRot();
            }
            this.warn(level, this.attackKind, this.attackTicks, this.attackWindup);
        } else if (this.attackTicks == this.attackWindup) {
            this.land(level, this.attackKind);
        } else if (this.attackTicks >= this.attackWindup + 12) {
            if (this.lowersAfter(this.attackKind)) {
                this.lowTicks = TitanRules.lowTicks(this.phase) + (species().flies() ? TitanRules.DIVE_TICKS : 0);
            }
            this.attackKind = -1;
            this.cooldown = Math.max(20, TitanRules.attackEvery(this.phase) - this.attackWindup - 12 - this.lowTicks);
        }
    }

    /** Somebody it is angry at and may hurt. */
    protected final boolean isFoe(Entity entity) {
        return this.foes.containsKey(entity.getUUID()) && entity instanceof LivingEntity living && living.isAlive()
                && !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** Every foe within {@code range}, loaded in this world. */
    protected final List<LivingEntity> foesWithin(ServerLevel level, double range) {
        List<LivingEntity> out = new ArrayList<>(this.foes.size());
        for (UUID id : this.foes.keySet()) {
            Entity entity = level.getEntity(id);
            if (entity instanceof LivingEntity living && this.isFoe(living)) {
                double dx = living.getX() - this.getX();
                double dz = living.getZ() - this.getZ();
                if (dx * dx + dz * dz <= range * range) {
                    out.add(living);
                }
            }
        }
        return out;
    }

    @Nullable
    private LivingEntity nearestFoe(ServerLevel level) {
        LivingEntity best = null;
        for (LivingEntity foe : this.foesWithin(level, 64.0D)) {
            if (best == null || this.distanceToSqr(foe) < this.distanceToSqr(best)) {
                best = foe;
            }
        }
        return best;
    }

    /** Hurts a foe by a share of this titan's attack damage, times the boss difficulty setting. */
    protected final void strike(ServerLevel level, LivingEntity foe, float share) {
        float damage = (float) (this.getAttributeValue(Attributes.ATTACK_DAMAGE) * share
                * NeroCreaturesConfig.BOSS_DIFFICULTY_MULTIPLIER.get());
        foe.hurtServer(level, this.damageSources().mobAttack(this), damage);
    }

    /** Pushes away from the titan; reaches the player's own screen too. */
    protected static void shove(Entity entity, double dx, double up, double dz) {
        entity.setDeltaMovement(entity.getDeltaMovement().add(dx, up, dz));
        //? if >=26.3 {
        entity.syncVelocity = true;
        //?} else {
        /*entity.hurtMarked = true;
        *///?}
    }

    /** A puff of the ground there. */
    protected final void dust(ServerLevel level, double x, double z, int count, double spread) {
        int height = TitanGround.surface(level, x, z);
        if (height == TitanGround.UNKNOWN) {
            return;
        }
        BlockState ground = level.getBlockState(BlockPos.containing(x, height - 1, z));
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, height + 0.1D, z, count,
                    spread, 0.1D, spread, 0.05D);
        }
    }

    protected final double ground() {
        return this.groundY;
    }

    private void rest(ServerLevel level) {
        if (!this.foes.isEmpty() || Titans.hunted(level)) {
            return;
        }
        long now = level.getGameTime();
        double share = this.getHealth() / this.getMaxHealth();
        double healed = TitanRules.healed(share, now, this.lastFight, 20L);
        if (healed > share) {
            this.setHealth((float) (healed * this.getMaxHealth()));
            this.phase = TitanRules.phase(healed);
            this.visuals().setPhase(this.phase);
        }
        if (this.visuals().brokenMask() != 0 && TitanRules.regrown(now, this.lastFight)) {
            this.visuals().setBrokenMask(0);
            this.visuals().holdPose(VisualPose.IDLE);
            this.fillWeakPoints();
        }
    }

    // --- being hurt ----------------------------------------------------------------------------

    protected final boolean allBroken(int mask) {
        return (mask & species().allBroken()) == species().allBroken();
    }

    public final boolean isBroken(int index) {
        return index < HULL && (this.visuals().brokenMask() & 1 << index) != 0;
    }

    //? if >=1.21.2 {
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //?} else {
    /*@Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(this.level() instanceof ServerLevel level)) {
            return super.hurt(source, amount);
        }
    *///?}
        return this.struck(level, source, amount, HULL);
    }

    /** A hit on the body ({@link #HULL} or more) or on a weak point. */
    boolean struck(ServerLevel level, DamageSource source, float amount, int index) {
        boolean bypass = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (GalleryDisplays.isDisplay(this) || bypass) {
            return super.hurtServer(level, source, amount);
        }
        if (!this.isAlive() || !BossDamageRules.accepts(playerBehind(source), false)) {
            return false;
        }
        int hunters = Math.max(Titans.hunters(level), this.playersAgainst(level));
        float worth = amount / TitanRules.toughness(hunters);
        int point = index < HULL ? index : this.aimedAt(source);
        if (point < 0 || this.isBroken(point)) {
            return this.wound(level, source,
                    worth * TitanRules.bodyShare(this.allBroken(this.visuals().brokenMask()), this.staggerTicks > 0));
        }
        if (this.tickCount < this.weakGrace[point]) {
            return false;
        }
        this.weakGrace[point] = this.tickCount + TitanRules.WEAK_POINT_GRACE;
        // Each weak point has its own grace; the body's must not swallow a hit on another one.
        //? if >=26.3 {
        this.setInvulnerableTime(0);
        //?} else {
        /*this.invulnerableTime = 0;
        *///?}
        boolean hurt = this.wound(level, source, worth);
        this.weakHealth[point] -= worth;
        if (hurt && this.isAlive() && this.weakHealth[point] <= 0.0F) {
            this.breakPoint(level, point);
        }
        return hurt;
    }

    private boolean wound(ServerLevel level, DamageSource source, float amount) {
        float before = this.getHealth();
        this.healthBeforeHit = before;
        boolean hurt = super.hurtServer(level, source, amount);
        this.healthBeforeHit = 0.0F;
        if (!hurt || !this.isAlive()) {
            return hurt;
        }
        this.provoke(level, source.getEntity());
        if (source.getEntity() instanceof ServerPlayer player) {
            Titans.hit(level, this, player, before - this.getHealth());
        }
        int now = TitanRules.phase(this.getHealth() / this.getMaxHealth());
        if (now > this.phase) {
            this.phase = now;
            this.visuals().setPhase(now);
            Titans.phase(level, this, now);
            if (this.allBroken(this.visuals().brokenMask())) {
                this.stagger(level, TitanRules.PHASE_STAGGER_TICKS);
            } else {
                this.cooldown = Math.min(this.cooldown, 10);
            }
        }
        return true;
    }

    /** How many players it is angry with. Their pets are no hunters of their own. */
    private int playersAgainst(ServerLevel level) {
        int players = 0;
        for (UUID id : this.foes.keySet()) {
            if (level.getPlayerByUUID(id) != null) {
                players++;
            }
        }
        return players;
    }

    private void provoke(ServerLevel level, @Nullable Entity attacker) {
        this.lastFight = level.getGameTime();
        if (attacker == null) {
            return;
        }
        int until = this.tickCount + TitanRules.ANGER_TICKS;
        this.foes.put(attacker.getUUID(), until);
        UUID owner = CreatureOwners.ownerUuid(attacker);
        if (owner != null) {
            this.foes.put(owner, until);
        }
    }

    private void breakPoint(ServerLevel level, int point) {
        this.visuals().setBroken(point, true);
        TitanSpecies.Part part = species().weakPoints().get(point);
        Vec3 at = this.placeOf(part);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.5D, 0.5D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 40, part.size() * 0.4D, part.size() * 0.4D, part.size() * 0.4D, 0.4D);
        ModSounds.TITAN_WEAK_POINT_BREAK.play(level, at.x, at.y, at.z, this.getSoundSource());
        if (this.allBroken(this.visuals().brokenMask())) {
            this.stagger(level, TitanRules.STAGGER_TICKS);
        } else if (this.attackKind < 0) {
            this.visuals().playPose(VisualPose.ABILITY_2, POSE_TICKS);
        }
    }

    private void stagger(ServerLevel level, int ticks) {
        this.attackKind = -1;
        this.lowTicks = 0;
        this.cooldown = 40;
        this.staggerTicks = ticks;
        if (species().flies()) {
            this.visuals().holdPose(VisualPose.REST);
        } else {
            this.visuals().playPose(VisualPose.ABILITY_2, POSE_TICKS);
        }
        this.staggered(level);
    }

    /** It has just lost its balance. */
    protected void staggered(ServerLevel level) {
    }

    public final boolean isStaggered() {
        return this.staggerTicks > 0;
    }

    /**
     * The unbroken weak point this hit was aimed at although it reached the body first, or -1. A look or a
     * flight path that passes through one counts, so a big body never shields its own weak points.
     */
    private int aimedAt(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct == null) {
            return -1;
        }
        Vec3 from;
        Vec3 way;
        if (direct == source.getEntity()) {
            if (!(direct instanceof Player player)) {
                return -1;
            }
            from = player.getEyePosition();
            way = player.getLookAngle().scale(5.0D);
        } else {
            way = direct.getDeltaMovement();
            if (way.lengthSqr() < 1.0E-4D) {
                return -1;
            }
            way = way.normalize().scale(4.0D);
            from = direct.position().subtract(way.scale(0.5D));
        }
        Vec3 to = from.add(way);
        int best = -1;
        double bestSqr = Double.MAX_VALUE;
        List<TitanSpecies.Part> points = species().weakPoints();
        for (int i = 0; i < points.size(); i++) {
            if (this.isBroken(i)) {
                continue;
            }
            Vec3 at = this.placeOf(points.get(i));
            AABB box = AABB.ofSize(at, points.get(i).size(), points.get(i).size(), points.get(i).size()).inflate(0.25D);
            double sqr = box.contains(from) ? 0.0D : box.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
            if (sqr < bestSqr) {
                best = i;
                bestSqr = sqr;
            }
        }
        return best;
    }

    private static boolean playerBehind(DamageSource source) {
        Entity attacker = source.getEntity();
        return attacker instanceof Player || CreatureOwners.ownerUuid(attacker) != null;
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (this.level() instanceof ServerLevel level && !GalleryDisplays.isDisplay(this)) {
            // The killing blow is still inside hurt(..): write it down before the shares are worked out.
            if (this.healthBeforeHit > 0.0F && cause.getEntity() instanceof ServerPlayer player) {
                Titans.hit(level, this, player, this.healthBeforeHit);
            }
            this.healthBeforeHit = 0.0F;
            Titans.felled(level, this);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 2.0D, this.getZ(), 4, 3.0D, 1.5D, 3.0D, 0.0D);
        }
    }

    // --- the parts --------------------------------------------------------------------------------

    /** Where the middle of a part is right now. */
    public final Vec3 placeOf(TitanSpecies.Part part) {
        return new Vec3(TitanRules.worldX(this.getX(), this.getYRot(), part.forward(), part.right()), this.getY() + part.up(),
                TitanRules.worldZ(this.getZ(), this.getYRot(), part.forward(), part.right()));
    }

    /** The part with this number, or null. */
    @Nullable
    static TitanSpecies.Part partOf(TitanSpecies species, int index) {
        List<TitanSpecies.Part> from = index >= HULL ? species.hull() : species.weakPoints();
        int at = index >= HULL ? index - HULL : index;
        return at >= 0 && at < from.size() ? from.get(at) : null;
    }

    private void carryParts(ServerLevel level) {
        int wanted = species().weakPoints().size() + species().hull().size();
        if (this.parts.size() != wanted || (this.tickCount % 20 == 0 && this.parts.stream().anyMatch(Entity::isRemoved))) {
            this.parts.forEach(Entity::discard);
            this.parts.clear();
            for (int i = 0; i < wanted; i++) {
                int points = species().weakPoints().size();
                TitanWeakPoint part = new TitanWeakPoint(ModEntities.TITAN_WEAK_POINT.get(), level);
                part.belongTo(this, i < points ? i : HULL + i - points);
                this.parts.add(part);
                level.addFreshEntity(part);
            }
        }
        for (TitanWeakPoint part : this.parts) {
            part.follow(this);
        }
    }

    // --- the walk cycle (client) ----------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        // A chunk that goes out of sight keeps an entity it does not save and wakes it later. By then the titan
        // lives on in the book or in another body, and this one must not become a second titan.
        if (this.tickCount > 1 && this.level() instanceof ServerLevel server && this.isAlive()
                && !GalleryDisplays.isDisplay(this) && !Titans.isBody(server, this)) {
            this.discard();
            return;
        }
        if (this.level().isClientSide()) {
            double dx = this.getX() - this.xo;
            double dz = this.getZ() - this.zo;
            double moved = Math.min(1.0D, Math.sqrt(dx * dx + dz * dz));
            this.gaitOld = this.gait;
            this.gaitAmountOld = this.gaitAmount;
            // One full cycle of the model's walk (2 pi at its frequency) per stride.
            this.gait += moved / species().stride() * (2.0D * Math.PI / 0.6662D);
            float full = (float) Math.min(1.0D, moved / (species().speed() * 0.6D));
            this.gaitAmount += (full - this.gaitAmount) * 0.15F;
        }
    }

    /** The walk cycle's place, in the unit the models use. Client only. */
    public final double gait(float partialTick) {
        return this.gaitOld + (this.gait - this.gaitOld) * partialTick;
    }

    /** 0 standing, 1 walking. Client only. */
    public final double gaitAmount(float partialTick) {
        return this.gaitAmountOld + (this.gaitAmount - this.gaitAmountOld) * partialTick;
    }

    // --- a thing this size --------------------------------------------------------------------------------

    /** The hull box: as wide as the species, from its belly to its back. */
    //? if >=1.21.4 {
    @Override
    protected AABB makeBoundingBox(Vec3 at) {
    //?} else {
    /*@Override
    protected AABB makeBoundingBox() {
        Vec3 at = this.position();
    *///?}
        TitanSpecies s = species();
        double half = s.boxWidth() * 0.5D;
        return new AABB(at.x - half, at.y + s.boxBottom(), at.z - half, at.x + half, at.y + s.boxTop(), at.z + half);
    }

    @Override
    public void travel(Vec3 input) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    /** Too big for potions of any kind. */
    //? if >=26.4 {
    // 26.4 made canBeAffected final; addEffect and forceAddEffect are the remaining ways in.
    @Override
    public boolean addEffect(MobEffectInstance effect, Entity source) {
        return false;
    }

    @Override
    public void forceAddEffect(MobEffectInstance effect, Entity source) {
    }
    //?} else {
    /*@Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }
    *///?}

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    //? if >=1.21 {
    @Override
    public boolean canUsePortal(boolean allowPassengers) {
    //?} else {
    /*@Override
    public boolean canChangeDimensions() {
    *///?}
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (GalleryDisplays.isDisplay(this)) {
            return GalleryDisplays.interact(this, player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }
}
