package za.co.neroland.nerocreatures.entity.rare;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocreatures.bestiary.BestiaryProgress;
import za.co.neroland.nerocreatures.conservatory.ConservatoryResidents;
import za.co.neroland.nerocreatures.entity.ai.shared.CadenceTimer;
import za.co.neroland.nerocreatures.entity.ai.shared.ProductTimer;
import za.co.neroland.nerocreatures.entity.base.CreatureTier;
import za.co.neroland.nerocreatures.entity.tame.LivestockCreature;
import za.co.neroland.nerocreatures.entity.visual.VisualPose;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.registry.ModItems;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.trait.TraitEffects;
import za.co.neroland.nerocreatures.trait.TraitPool;

/**
 * The Nimbus Calf: a woolly calf that weighs next to nothing. It bobs up a little whenever it stands about
 * and sinks back slowly, drifts down from any height unhurt, and gives {@code cloud_fleece} to shears. It
 * is too light to carry anybody.
 *
 * <p>Walking uses vanilla's ground path finding: the calf only lifts off while it has nowhere to go.
 */
public class NimbusCalf extends LivestockCreature implements RareSpecies {

    private static final String PRODUCT_KEY = "nerocreatures:fleece";
    private static final int DEFAULT_FLEECE_TICKS = 7000;
    private static final int SHORN_POSE_TICKS = 10;

    private final CadenceTimer growth = new CadenceTimer(RareRules.GROWTH_STEP);
    @Nullable
    private ProductTimer product;
    private int savedProgress;

    public NimbusCalf(EntityType<? extends NimbusCalf> type, Level level) {
        super(type, level, CreatureTier.COMMON);
        //? if <1.20.5 {
        /*this.setMaxUpStep(1.0F);
        *///?}
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivestockCreature.createPetAttributes(CreatureTier.COMMON)
                .add(Attributes.MAX_HEALTH, 16.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D)
                //? if >=1.20.5 {
                .add(Attributes.STEP_HEIGHT, 1.0D)
                //?}
                .add(Attributes.GRAVITY, 0.015D)
                .add(Attributes.SAFE_FALL_DISTANCE, 1000.0D);
    }

    private ProductTimer product() {
        if (this.product == null) {
            this.product = new ProductTimer(RareRules.productTicks(this.productIntervalTicks(), DEFAULT_FLEECE_TICKS),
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

    /** Nobody rides a cloud. */
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    // --- bobbing and fleece ---------------------------------------------------------------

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
        if (RareRules.bobs(this.onGround() && !this.isInWater(), this.getNavigation().isDone(), this.isLeashed(),
                this.random.nextInt(RareRules.BOB_CHANCE))) {
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x, RareRules.BOB_LIFT, motion.z);
            if (this.random.nextInt(4) == 0) {
                level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.05D, this.getZ(),
                        2, 0.25D, 0.02D, 0.25D, 0.0D);
            }
        }
        if (this.growth.ready(level.getGameTime(), this.getId())) {
            if (this.canProduce()) {
                this.product().advance(RareRules.GROWTH_STEP);
            }
            this.visuals().setStage(this.isBaby() ? 0 : this.product().stage());
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (GalleryDisplays.isDisplay(this)) {
            return GalleryDisplays.interact(this, player, hand);
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof ShearsItem && !this.isBaby()) {
            return BestiaryProgress.noteHarvest(player, this, this.shear(player, hand, held));
        }
        RareSpecies.explainRefusal(this, player, hand);
        return super.mobInteract(player, hand);
    }

    private InteractionResult shear(Player player, InteractionHand hand, ItemStack shears) {
        if (!(this.level() instanceof ServerLevel level)) {
            return this.visuals().stage() >= RareRules.PRODUCT_STAGES ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!this.product().isReady()) {
            return InteractionResult.PASS;
        }
        int rolls = TraitEffects.productRolls(this.traits(), TraitPool.get(), this.random);
        int count = this.product().harvest(2, base -> RareRules.yield(base, rolls));
        if (count > 0) {
            this.spawnAtLocation(level, new ItemStack(ModItems.CLOUD_FLEECE.get(), count));
        }
        shears.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        this.markHusbanded();
        level.playSound(null, this.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.6D, this.getZ(),
                8, 0.4D, 0.3D, 0.4D, 0.01D);
        this.visuals().playPose(VisualPose.ABILITY, SHORN_POSE_TICKS);
        this.visuals().setStage(this.product().stage());
        return InteractionResult.SUCCESS_SERVER;
    }

    // --- sounds ------------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.NIMBUS_CALF_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.NIMBUS_CALF_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.NIMBUS_CALF_DEATH.get();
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
        if (GalleryDisplays.isDisplay(this)) {
            this.showFleece();
        }
    }

    /** Gallery: stands in full fleece. A display grows none of its own. */
    public void showFleece() {
        this.visuals().setStage(RareRules.PRODUCT_STAGES);
    }
}
