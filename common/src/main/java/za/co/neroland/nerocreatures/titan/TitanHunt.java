package za.co.neroland.nerocreatures.titan;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

/**
 * One hunt that a Hunt Horn called: a fight id for {@code boss/BossContributionState}, the bar everybody
 * nearby sees, and the clock that gives the hunt up when nobody is left. Session memory only; who hunts
 * and how much each did is kept in the contribution store like any summoned fight.
 */
final class TitanHunt {

    private final UUID fight = UUID.randomUUID();
    private final TitanSpecies species;
    private final ServerBossEvent bar;
    private int emptySeconds;

    TitanHunt(TitanSpecies species, Component name) {
        this.species = species;
        BossEvent.BossBarColor colour = switch (species) {
            case MOUNTAINBACK -> BossEvent.BossBarColor.GREEN;
            case STILTSTRIDER -> BossEvent.BossBarColor.YELLOW;
            case SKYRAFTER -> BossEvent.BossBarColor.BLUE;
        };
        //? if >=26.1 {
        this.bar = new ServerBossEvent(UUID.randomUUID(), name, colour, BossEvent.BossBarOverlay.NOTCHED_10);
        //?} else {
        /*this.bar = new ServerBossEvent(name, colour, BossEvent.BossBarOverlay.NOTCHED_10);
        *///?}
    }

    UUID fight() {
        return this.fight;
    }

    TitanSpecies species() {
        return this.species;
    }

    /** Once a second: who sees the bar, how full it is, and whether the hunt is given up. */
    boolean second(ServerLevel level, double x, double z, float health) {
        Set<ServerPlayer> near = new HashSet<>();
        boolean somebody = false;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - x;
            double dz = player.getZ() - z;
            if (dx * dx + dz * dz <= HuntRules.BAR_RANGE * HuntRules.BAR_RANGE) {
                near.add(player);
                this.bar.addPlayer(player);
                somebody |= player.isAlive() && !player.isSpectator();
            }
        }
        for (ServerPlayer shown : Set.copyOf(this.bar.getPlayers())) {
            if (!near.contains(shown)) {
                this.bar.removePlayer(shown);
            }
        }
        this.bar.setProgress(Math.max(0.0F, Math.min(1.0F, health)));
        this.emptySeconds = HuntRules.emptySeconds(this.emptySeconds, somebody);
        return !HuntRules.givenUp(this.emptySeconds);
    }

    void end() {
        this.bar.removeAllPlayers();
        this.bar.setVisible(false);
    }
}
