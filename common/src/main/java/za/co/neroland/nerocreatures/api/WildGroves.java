package za.co.neroland.nerocreatures.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocreatures.ecosystem.WildBalance;
import za.co.neroland.nerocreatures.ecosystem.WildNests;

/**
 * What a mod with living trees can tell the wild: a grove is doing well, and an old tree has room for a nest.
 * Call on the server thread. Neither call loads a chunk, and nothing about a player is asked or kept.
 */
public final class WildGroves {

    private WildGroves() {
    }

    /**
     * A grove had a good day: the grazers and predators of the region around {@code grove} rise a little, up to
     * a plentiful level and no further. Meant to be called once a Minecraft day for each grove; when the calls stop, the
     * region goes back to ordinary within days. Does nothing while the wild balance is switched off.
     *
     * @param health how well the grove is doing, 0 to 1
     */
    public static void goodDay(ServerLevel level, BlockPos grove, double health) {
        WildBalance.groveDay(level, grove, health);
    }

    /**
     * Offers the free block {@code site} on top of a bough to a gentle flying creature that lives in this
     * country. The bough below has to be in the block tag {@code nerocreatures:wild_nest_boughs} and flat on top. The
     * rules of every wild nest decide: the server's settings, the cap, the distance to the next nest, land claims
     * and the world spawn. Meant to be called now and then for a tree that is old enough.
     *
     * @return whether a nest was built
     */
    public static boolean offerBough(ServerLevel level, BlockPos site) {
        return WildNests.settleInTree(level, site);
    }
}
