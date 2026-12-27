package za.co.neroland.nerocreatures.item;


import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.registry.ModSounds;
import za.co.neroland.nerocreatures.titan.TitanRules;
import za.co.neroland.nerocreatures.titan.Titans;

/**
 * The Hunt Horn. Near a titan it calls the hunt; further off the titan answers and gives away roughly where
 * it is; with none in earshot nothing answers. Only the caller is told, and nobody is told who called.
 */
public class HuntHornItem extends Item {

    public HuntHornItem(Item.Properties properties) {
        super(properties);
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*@Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    *///?}
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && player instanceof ServerPlayer caller) {
            this.call(server, caller, stack);
        }
        //? if >=1.21.2 {
        return InteractionResult.SUCCESS;
        //?} else {
        /*return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        *///?}
    }

    private void call(ServerLevel level, ServerPlayer player, ItemStack stack) {
        int ticks = NeroCreaturesConfig.HUNT_HORN_COOLDOWN_SECONDS.get() * 20;
        //? if >=1.21.2 {
        player.getCooldowns().addCooldown(stack, ticks);
        //?} else {
        /*player.getCooldowns().addCooldown(stack.getItem(), ticks);
        *///?}
        ModSounds.HUNT_HORN_CALL.play(level, player.getX(), player.getY(), player.getZ(), SoundSource.PLAYERS);
        Titans.HornAnswer answer = Titans.horn(level, player.getX(), player.getZ());
        Component line = switch (answer.answer()) {
            // Everybody near, the caller included, has just been told.
            case CALL -> null;
            case ALREADY_CALLED -> Component.translatable("message.nerocreatures.hunt_horn.already_called");
            case NOTHING -> Component.translatable("message.nerocreatures.hunt_horn.nothing");
            case FAR -> Component.translatable("message.nerocreatures.hunt_horn.far",
                    Component.translatable("hud.nerocreatures.titan.way." + TitanRules.compass(answer.dx(), answer.dz())),
                    TitanRules.roughDistance(Math.sqrt(answer.dx() * answer.dx() + answer.dz() * answer.dz())));
        };
        if (line != null) {
            player.sendSystemMessage(line, true);
        }
    }
}
