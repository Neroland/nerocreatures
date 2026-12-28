package za.co.neroland.nerocreatures.entity.rare;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerocreatures.conservatory.ConservatoryResidents;
import za.co.neroland.nerocreatures.entity.ai.shared.CadenceTimer;
import za.co.neroland.nerocreatures.entity.ai.shared.ProductTimer;
import za.co.neroland.nerocreatures.entity.base.CreatureTier;
import za.co.neroland.nerocreatures.entity.tame.LivestockCreature;
import za.co.neroland.nerocreatures.entity.visual.VisualPose;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.registry.ModItems;
import za.co.neroland.nerocreatures.registry.ModParticles;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.trait.TraitEffects;
import za.co.neroland.nerocreatures.trait.TraitPool;

/**
 * The Opal Strutter: a proud ground bird. When a player or another strutter is near it stops now and then,
 * turns to them and opens its fan ({@link VisualPose#ABILITY} on the model); two strutters answer each
 * other. It drops an {@code opal_plume} by itself on a timer.
 *
 * <p>Cost: one small entity query every 15 seconds per bird.
 */
public class OpalStrutter extends LivestockCreature implements RareSpecies {

    private static final String PRODUCT_KEY = "nerocreatures:plume";
    private static final int DEFAULT_PLUME_TICKS = 9000;

    private final CadenceTimer growth = new CadenceTimer(RareRules.GROWTH_STEP);
    private final CadenceTimer display = new CadenceTimer(RareRules.DISPLAY_INTERVAL);
    @Nullable
    private ProductTimer product;
    private int savedProgress;
    @Nullable
    private LivingEntity audience;
    private int displayTicks;

    public OpalStrutter(EntityType<? extends OpalStrutter> type, Level level) {
        super(type, level, CreatureTier.LESSER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivestockCreature.createPetAttributes(CreatureTier.LESSER)
                .add(Attributes.MAX_HEALTH, 12.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D)
                .add(Attributes.GRAVITY, 0.04D)
                .add(Attributes.SAFE_FALL_DISTANCE, 24.0D);
    }

    private ProductTimer product() {
        if (this.product == null) {
            this.product = new ProductTimer(RareRules.productTicks(this.productIntervalTicks(), DEFAULT_PLUME_TICKS),
                    RareRules.PRODUCT_STAGES, RareRules.PRODUCT_CAP);
            this.product.setProgress(this.savedProgress);
        }
        return this.product;
    }

    @Override
    public boolean canProduce() {
        return this.isAlive() && !this.isBaby();
    }

    // --- rare: breeds only in a comfortable conservatory, never despawns ----------------

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && ConservatoryResidents.rareMayBreed(this);
    }

    @Override
    public boolean canMate(Animal partner) {
        return super.canMate(partner) && ConservatoryResidents.rareMayBreed(this);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    // --- fan and plumes -----------------------------------------------------------------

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
        if (this.displayTicks > 0) {
            this.keepDisplaying();
        }
        if (this.farTick().skip(this)) {
            return;
        }
        long now = level.getGameTime();
        if (this.growth.ready(now, this.getId())) {
            this.growPlumes(level);
        }
        if (this.displayTicks == 0 && this.display.ready(now, this.getId())) {
            this.lookForAudience(level);
        }
    }

    private void growPlumes(ServerLevel level) {
        if (!this.canProduce()) {
            this.visuals().setStage(0);
            return;
        }
        ProductTimer timer = this.product();
        timer.advance(RareRules.GROWTH_STEP);
        if (timer.isReady()) {
            int rolls = TraitEffects.productRolls(this.traits(), TraitPool.get(), this.random);
            int count = timer.harvest(1, base -> RareRules.yield(base, rolls));
            if (count > 0) {
                this.spawnAtLocation(level, new ItemStack(ModItems.OPAL_PLUME.get(), count));
                this.showFan(null);
            }
        }
        this.visuals().setStage(timer.stage());
    }

    private void lookForAudience(ServerLevel level) {
        if (this.isBaby() || this.isInWater() || this.getLastHurtByMob() != null) {
            return;
        }
        double r = RareRules.DISPLAY_RADIUS;
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(r, 3.0D, r),
                e -> e != this && e.isAlive() && !e.isSpectator() && (e instanceof Player || e instanceof OpalStrutter other
                        && !other.isBaby() && !GalleryDisplays.isDisplay(other)));
        if (near.isEmpty()) {
            return;
        }
        LivingEntity chosen = near.get(this.random.nextInt(near.size()));
        this.showFan(chosen);
        if (chosen instanceof OpalStrutter rival && rival.displayTicks == 0) {
            rival.showFan(this);
        }
    }

    private void showFan(@Nullable LivingEntity towards) {
        this.audience = towards;
        this.displayTicks = RareRules.DISPLAY_TICKS;
        this.visuals().playPose(VisualPose.ABILITY, RareRules.DISPLAY_TICKS);
        ModSounds.OPAL_STRUTTER_AMBIENT.play(this);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ModParticles.PRISM_GLINT.get(), this.getX(), this.getY() + this.getBbHeight() * 0.8D,
                    this.getZ(), 6, 0.4D, 0.3D, 0.4D, 0.01D);
        }
    }

    private void keepDisplaying() {
        this.displayTicks--;
        if (this.getLastHurtByMob() != null || this.displayTicks == 0) {
            this.displayTicks = 0;
            this.audience = null;
            return;
        }
        this.getNavigation().stop();
        if (this.audience != null && this.audience.isAlive()) {
            this.getLookControl().setLookAt(this.audience, 30.0F, 30.0F);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!GalleryDisplays.isDisplay(this)) {
            RareSpecies.explainRefusal(this, player, hand);
        }
        return super.mobInteract(player, hand);
    }

    // --- sounds ------------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.OPAL_STRUTTER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.OPAL_STRUTTER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.OPAL_STRUTTER_DEATH.get();
    }

    // --- persistence -----------------------------------------------------------------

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
        output.putInt(PRODUCT_KEY, this.product == null ? this.savedProgress : this.product.progress());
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
        this.savedProgress = Math.max(0, input.getIntOr(PRODUCT_KEY, 0));
        if (this.product != null) {
            this.product.setProgress(this.savedProgress);
        }
        this.visuals().setStage(this.isBaby() ? 0 : this.product().stage());
    }
}
