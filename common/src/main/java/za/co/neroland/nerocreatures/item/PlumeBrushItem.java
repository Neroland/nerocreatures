package za.co.neroland.nerocreatures.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocreatures.entity.rare.GlimmerHare;
import za.co.neroland.nerocreatures.entity.tame.LivestockCreature;
import za.co.neroland.nerocreatures.entity.tame.TameableCreature;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.registry.ModParticles;

/**
 * The Plume Brush: grooms a pet of your own or kept livestock. A groomed animal's next young gets a much
 * better chance at good traits (see {@code ConservatoryResidents#inherit}); the grooming is spent on it.
 * It also takes a Glimmer Hare's tuft, like an ordinary brush. No strength, health or speed in it.
 */
public class PlumeBrushItem extends Item {

    public static final int DURABILITY = 64;

    public PlumeBrushItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
            InteractionHand hand) {
        if (!(target instanceof TameableCreature animal) || GalleryDisplays.isDisplay(animal) || !animal.breedable()
                || animal.isBaby()) {
            return InteractionResult.PASS;
        }
        if (animal.isTameable() && !animal.isOwnedBy(player)) {
            return InteractionResult.PASS;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        // The hand's own stack: in creative the one passed in is a copy.
        ItemStack held = player.getItemInHand(hand);
        if (animal instanceof GlimmerHare hare && hare.brush(player, hand, held).consumesAction()) {
            return InteractionResult.SUCCESS;
        }
        if (animal.isGroomed()) {
            tell(player, "already", animal);
            return InteractionResult.SUCCESS;
        }
        animal.setGroomed(true);
        if (animal instanceof LivestockCreature livestock) {
            livestock.markHusbanded();
        }
        held.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        level.playSound(null, animal.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0F, 1.1F);
        level.sendParticles(ModParticles.PRISM_GLINT.get(), animal.getX(), animal.getY() + animal.getBbHeight() * 0.7D,
                animal.getZ(), 10, 0.4D, 0.3D, 0.4D, 0.01D);
        tell(player, "done", animal);
        return InteractionResult.SUCCESS;
    }

    private static void tell(Player player, String key, TameableCreature animal) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(Component.translatable("message.nerocreatures.groom." + key,
                    animal.getType().getDescription()), true);
        }
    }
}
