package za.co.neroland.nerocreatures.block;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/** What a wild nest is built of. Names are saved in worlds: never rename one. */
public enum WildNestLook implements StringRepresentable {
    BURROW, MOSS, CRYSTAL, ICE, EMBER;

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public WildNestLook next() {
        return values()[(this.ordinal() + 1) % values().length];
    }
}
