package za.co.neroland.nerocreatures.entity.rare;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocreatures.bestiary.BestiaryProgress;
import za.co.neroland.nerocreatures.conservatory.ConservatoryResidents;
import za.co.neroland.nerocreatures.conservatory.NestFinder;
import za.co.neroland.nerocreatures.entity.ai.shared.CadenceTimer;
import za.co.neroland.nerocreatures.entity.ai.shared.ProductTimer;
import za.co.neroland.nerocreatures.entity.base.CreatureTier;
import za.co.neroland.nerocreatures.entity.tame.TameableCreature;
import za.co.neroland.nerocreatures.entity.visual.VisualPose;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.registry.ModItems;
import za.co.neroland.nerocreatures.registry.ModParticles;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.trait.TraitEffects;
import za.co.neroland.nerocreatures.trait.TraitPool;

/**
 * The Glimmer Hare: a tiny, quick pet that glows at night and knows where wild nests are. Every half
 * minute it asks {@link NestFinder}; when there is one within reach it stops, lights up
 * ({@link VisualPose#ABILITY}) and looks that way, with a short trail of glints. A brush takes a tuft of
 * its glowing fur once that has grown.
 *
 * <p>Cost: one nest question every 30 seconds, which must not load chunks; everything else is a timer.
 */
public class GlimmerHare extends TameableCreature implements RareSpecies {

    /** {@code visuals().form()} at night: the fur glows. */
    public static final int FORM_GLOWING = 1;

    private static final String PRODUCT_KEY = "nerocreatures:tuft";
    private static final int DEFAULT_TUFT_TICKS = 8000;

    private final CadenceTimer growth = new CadenceTimer(RareRules.GROWTH_STEP);
    private final CadenceTimer sniff = new CadenceTimer(RareRules.POINT_INTERVAL);
    @Nullable
    private ProductTimer product;
    private int savedProgress;
    @Nullable
    private Vec3 pointingAt;
    private int pointTicks;

    public GlimmerHare(EntityType<? extends GlimmerHare> type, Level level) {
        super(type, level, CreatureTier.LESSER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TameableCreature.createPetAttributes(CreatureTier.LESSER)
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.36D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 20.0D)
                .add(Attributes.JUMP_STRENGTH, 0.5D)
                .add(Attributes.SAFE_FALL_DISTANCE, 8.0D);
    }

    @Override
    public boolean breedable() {
        return true;
    }

    @Override
    public Item tamingFood() {
        return Items.GLOW_BERRIES;
    }

    /** Its company is a little light in the dark: a few glints around the two of them, nothing more. */
    @Override
    protected void applyOwnerPerk(ServerLevel level, Player owner) {
        if (this.visuals().form() == FORM_GLOWING && this.random.nextInt(3) == 0) {
            level.sendParticles(ModParticles.PRISM_GLINT.get(), this.getX(), this.getY() + 0.4D, this.getZ(),
                    2, 0.3D, 0.2D, 0.3D, 0.005D);
        }
    }

    private ProductTimer product() {
        if (this.product == null) {
            this.product = new ProductTimer(RareRules.productTicks(this.productIntervalTicks(), DEFAULT_TUFT_TICKS),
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

    // --- glow, fur and pointing ---------------------------------------------------------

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
        if (this.pointTicks > 0) {
            this.keepPointing(level);
        }
        long now = level.getGameTime();
        if (this.growth.ready(now, this.getId())) {
            this.visuals().setForm(level.isDarkOutside() ? FORM_GLOWING : 0);
            if (this.canProduce()) {
                this.product().advance(RareRules.GROWTH_STEP);
            }
            this.visuals().setStage(this.isBaby() ? 0 : this.product().stage());
        }
        if (this.pointTicks == 0 && this.sniff.ready(now, this.getId()) && !this.isResting() && !this.isInLove()) {
            this.sniffForNest(level);
        }
    }

    private void sniffForNest(ServerLevel level) {
        BlockPos nest = NestFinder.nearest(level, this.blockPosition());
        if (nest == null || !RareRules.pointsAt(this.distanceToSqr(Vec3.atCenterOf(nest)), NestFinder.RADIUS)) {
            return;
        }
        this.pointingAt = Vec3.atCenterOf(nest);
        this.pointTicks = RareRules.POINT_TICKS;
        this.visuals().playPose(VisualPose.ABILITY, RareRules.POINT_TICKS);
        ModSounds.GLIMMER_HARE_AMBIENT.play(this);
    }

    /** Stands still, looks towards the nest, and sends glints a few blocks that way. */
    private void keepPointing(ServerLevel level) {
        this.pointTicks--;
        Vec3 target = this.pointingAt;
        if (target == null) {
            this.pointTicks = 0;
            return;
        }
        this.getNavigation().stop();
        this.getLookControl().setLookAt(target.x, target.y, target.z);
        if (this.pointTicks % 6 == 0) {
            Vec3 from = this.position().add(0.0D, this.getBbHeight() * 0.8D, 0.0D);
            Vec3 way = target.subtract(from).normalize();
            double reach = 0.5D + (RareRules.POINT_TICKS - this.pointTicks) * 0.06D;
            Vec3 at = from.add(way.scale(reach));
            level.sendParticles(ModParticles.PRISM_GLINT.get(), at.x, at.y, at.z, 3, 0.05D, 0.05D, 0.05D, 0.0D);
        }
        if (this.pointTicks == 0) {
            this.pointingAt = null;
        }
    }

    // --- brushing -----------------------------------------------------------------------

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (GalleryDisplays.isDisplay(this)) {
            return GalleryDisplays.interact(this, player, hand);
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.BRUSH) && !this.isBaby() && (!this.isTame() || this.isOwnedBy(player))) {
            return this.brush(player, hand, held);
        }
        RareSpecies.explainRefusal(this, player, hand);
        return super.mobInteract(player, hand);
    }

    /** Takes the grown tuft, for a brush or a Plume Brush. */
    public InteractionResult brush(Player player, InteractionHand hand, ItemStack brush) {
        if (!(this.level() instanceof ServerLevel level)) {
            return this.visuals().stage() >= RareRules.PRODUCT_STAGES ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (this.isBaby() || !this.product().isReady()) {
            return InteractionResult.PASS;
        }
        int rolls = TraitEffects.productRolls(this.traits(), TraitPool.get(), this.random);
        int count = this.product().harvest(1, base -> RareRules.yield(base, rolls));
        if (count > 0) {
            this.spawnAtLocation(level, new ItemStack(ModItems.GLIMMER_TUFT.get(), count));
        }
        brush.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        level.playSound(null, this.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0F, 1.3F);
        level.sendParticles(ModParticles.PRISM_GLINT.get(), this.getX(), this.getY() + 0.4D, this.getZ(),
                8, 0.25D, 0.2D, 0.25D, 0.01D);
        this.visuals().setStage(this.product().stage());
        return BestiaryProgress.noteHarvest(player, this, InteractionResult.SUCCESS_SERVER);
    }

    // --- sounds ------------------------------------------------------------------------

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.GLIMMER_HARE_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.GLIMMER_HARE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.GLIMMER_HARE_DEATH.get();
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
