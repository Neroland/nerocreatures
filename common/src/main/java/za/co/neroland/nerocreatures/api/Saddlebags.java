package za.co.neroland.nerocreatures.api;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.item.ItemStack;

/**
 * Where another mod registers the items a mount can wear as saddlebags. Register during mod construction, on both
 * sides; NeroCreatures itself registers none, and without one a mount takes a chest as before.
 */
public final class Saddlebags {

    private static final List<SaddlebagType> TYPES = new CopyOnWriteArrayList<>();

    private Saddlebags() {
    }

    public static void register(SaddlebagType type) {
        TYPES.add(Objects.requireNonNull(type, "type"));
    }

    /** The type that takes {@code stack}, first registered first, or {@code null}. */
    @Nullable
    public static SaddlebagType typeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (SaddlebagType type : TYPES) {
            if (type.fits(stack)) {
                return type;
            }
        }
        return null;
    }
}
