package za.co.neroland.nerocreatures.ecosystem;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.item.FieldReport;

/**
 * The living ecosystem's one door to the rest of the mod: the clock, the death hook and the scanner's lines.
 * The parts are {@link WildBalance}, {@link WildNests}, {@link Territories} and {@link MigratingHerds}.
 */
public final class Ecosystem {

    private static int clock;

    private Ecosystem() {
    }

    /** Common init: the Field Scanner's lines about the country. */
    public static void init() {
        FieldReport.register(EcosystemReport::append);
        za.co.neroland.nerocreatures.conservatory.NestFinder.bind((level, from, radius) -> WildNests.nearest(level, from, radius).orElse(null));
    }

    /** Every server tick; works once every {@link MigrationRules#STEP_TICKS}. */
    public static void serverTick(MinecraftServer server) {
        if (++clock < MigrationRules.STEP_TICKS) {
            return;
        }
        clock = 0;
        for (ServerLevel level : server.getAllLevels()) {
            MigratingHerds.tick(level);
            if (!level.players().isEmpty()) {
                Territories.tick(level, WildBalance.get(level));
            }
        }
    }

    /** Another server: nothing of the last one's visits stays. */
    public static void reset() {
        clock = 0;
        Territories.reset();
    }

    /**
     * A creature is dying. A wild one is missed by its side of the balance, more so at a player's hand; who the
     * player was is not kept.
     */
    public static void onDeath(Mob mob, DamageSource source) {
        if (!(mob.level() instanceof ServerLevel level) || GalleryDisplays.isDisplay(mob) || EcosystemTie.kept(mob)) {
            return;
        }
        BalanceRules.Side side = WildBalance.sideOf(mob.getType());
        if (side != null) {
            WildBalance.lower(level, mob.blockPosition(), side,
                    BalanceRules.deathCost(side, source.getEntity() instanceof Player));
        }
    }
}
