package za.co.neroland.nerocreatures.entity.rare;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocreatures.conservatory.ConservatoryResidents;
import za.co.neroland.nerocreatures.entity.tame.TameableCreature;

/**
 * Marks a species that is never found in the wild: it hatches from a rare egg and breeds only in a
 * comfortable conservatory.
 */
public interface RareSpecies {

    /**
     * Tells a player who offers food outside a good conservatory why nothing happens, so the food is not a
     * riddle. Server side, main hand, action bar of that player only.
     */
    static void explainRefusal(TameableCreature animal, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer && !animal.isBaby()
                && animal.getAge() == 0 && !animal.isInLove() && animal.getHealth() >= animal.getMaxHealth()
                && animal.isSpeciesFood(held) && !ConservatoryResidents.rareMayBreed(animal)) {
            serverPlayer.sendSystemMessage(Component.translatable("message.nerocreatures.rare_needs_conservatory",
                    animal.getType().getDescription()), true);
        }
    }
}
