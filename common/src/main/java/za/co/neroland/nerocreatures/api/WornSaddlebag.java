package za.co.neroland.nerocreatures.api;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** One bag on one mount, as the mod that owns the item sees it while its menu is open. */
public interface WornSaddlebag {

    /** The live stack on the mount, to read and write in place; empty once the bag has been taken off. */
    ItemStack stack();

    /** Call after the stack's data changed. */
    void changed();

    /**
     * Whether {@code player} may still use the bag: they own the mount, it is alive and near them, and this same bag
     * is still on it.
     */
    boolean stillValid(Player player);

    /** The mount's display name, for a menu title. */
    Component title();
}
