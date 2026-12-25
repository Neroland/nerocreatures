package za.co.neroland.nerocreatures.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * An item from another mod (a backpack) that a saddled mount can carry instead of chest panniers. The mount keeps the
 * very item, with everything stored on it, and gives the same item back when it is taken off, when the mount dies and
 * when it is released. Register with {@link Saddlebags#register}.
 */
public interface SaddlebagType {

    /**
     * Whether this stack can be hung on a mount. Asked on the client and on the server, which must agree, and it must
     * not change the stack.
     */
    boolean fits(ItemStack stack);

    /**
     * Opens the bag for the mount's owner (server only; NeroCreatures has already checked who asks and how far away
     * they are). The menu must stay open only while {@link WornSaddlebag#stillValid} answers true, and must call
     * {@link WornSaddlebag#changed} after writing to the stack.
     */
    void open(ServerPlayer owner, WornSaddlebag bag);
}
