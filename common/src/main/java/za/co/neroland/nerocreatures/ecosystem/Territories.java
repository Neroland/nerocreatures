package za.co.neroland.nerocreatures.ecosystem;

import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.entity.ai.shared.EcosystemTags;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.progression.CreatureMilestones;

/**
 * The defended ground round each wild nest: who is on it, how long already, and whether its residents have a
 * reason to be cross with them.
 *
 * <p><b>Session memory only.</b> A visit is a nest and three times, held for a connected player and dropped when
 * they walk off, change world or leave the server. Nothing of it is saved, logged or shown to anybody else.
 */
public final class Territories {

    /** Rivals looked at per search. */
    private static final int MAX_RIVALS = 6;

    private static final class Visit {
        private final ServerLevel level;
        private final BlockPos nest;
        private final long enteredAt;
        private long angryUntil;

        Visit(ServerLevel level, BlockPos nest, long enteredAt) {
            this.level = level;
            this.nest = nest;
            this.enteredAt = enteredAt;
        }
    }

    private record Notice(BlockPos nest, long at) {
    }

    private static final Map<ServerPlayer, Visit> VISITS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Notice> NOTICES = new WeakHashMap<>();

    private Territories() {
    }

    static void reset() {
        VISITS.clear();
        NOTICES.clear();
    }

    /** Once a second: who stands on whose ground. */
    static void tick(ServerLevel level, WildBalance data) {
        boolean on = NeroCreaturesConfig.WILD_NESTS.get() && !data.nests().isEmpty();
        long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            WildBalance.NestEntry nest = on && !player.isSpectator()
                    ? WildNests.nearestEntry(level, player.blockPosition(), WildNestRules.TERRITORY) : null;
            Visit visit = VISITS.get(player);
            if (nest == null) {
                // Whoever broke a nest is remembered by its residents for a while, though it is off the map.
                if (visit != null && (visit.level != level || now >= visit.angryUntil)) {
                    VISITS.remove(player);
                }
                continue;
            }
            if (visit == null || visit.level != level || !visit.nest.equals(nest.pos())) {
                VISITS.put(player, new Visit(level, nest.pos(), now));
                entered(player, nest, now);
            }
        }
    }

    private static void entered(ServerPlayer player, WildBalance.NestEntry nest, long now) {
        NestSpecies species = NestSpecies.of(nest.species());
        if (species == null || species.type() == null) {
            return;
        }
        CreatureMilestones.record(player, CreatureMilestones.FIRST_WILD_NEST);
        Notice last = NOTICES.get(player);
        if (last != null && last.nest().equals(nest.pos()) && !WildNestRules.noticeDue(now, last.at())) {
            return;
        }
        NOTICES.put(player, new Notice(nest.pos(), now));
        boolean defended = species.fights() && NeroCreaturesConfig.NEST_TERRITORIES.get();
        player.sendSystemMessage(Component.translatable(defended ? "message.nerocreatures.territory.defended"
                : "message.nerocreatures.territory.peaceful", species.type().getDescription()), true);
    }

    /** The residents of {@code nest} are cross with this player for a while: they touched an egg. */
    public static void anger(ServerLevel level, BlockPos nest, Player player) {
        if (player instanceof ServerPlayer visitor) {
            Visit visit = VISITS.get(visitor);
            if (visit == null || visit.level != level || !visit.nest.equals(nest)) {
                visit = new Visit(level, nest.immutable(), level.getGameTime());
                VISITS.put(visitor, visit);
            }
            visit.angryUntil = level.getGameTime() + WildNestRules.EGG_ANGER_TICKS;
        }
    }

    /** Whom {@code resident} should drive off its nest's ground, or null when all is quiet. */
    @Nullable
    static LivingEntity intruder(ServerLevel level, Mob resident, BlockPos nest) {
        LivingEntity best = null;
        double bestSqr = Double.MAX_VALUE;
        if (level.getDifficulty() != Difficulty.PEACEFUL) {
            for (Map.Entry<ServerPlayer, Visit> entry : VISITS.entrySet()) {
                ServerPlayer player = entry.getKey();
                Visit visit = entry.getValue();
                if (visit.level == level && visit.nest.equals(nest) && mayFight(player, resident)
                        && provoked(level, player, visit)) {
                    double sqr = resident.distanceToSqr(player);
                    if (sqr < bestSqr) {
                        best = player;
                        bestSqr = sqr;
                    }
                }
            }
        }
        return best != null || !NeroCreaturesConfig.NEST_TERRITORIES.get() ? best : rival(level, resident, nest);
    }

    private static boolean provoked(ServerLevel level, ServerPlayer player, Visit visit) {
        return WildNestRules.provoked(NeroCreaturesConfig.NEST_TERRITORIES.get(), level.getGameTime(), visit.enteredAt,
                NeroCreaturesConfig.TERRITORY_LINGER_SECONDS.get() * 20, visit.angryUntil,
                player.distanceToSqr(visit.nest.getX() + 0.5D, visit.nest.getY(), visit.nest.getZ() + 0.5D));
    }

    private static boolean mayFight(ServerPlayer player, Mob resident) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative() && player.level() == resident.level()
                && resident.canAttack(player);
    }

    /** A wild hunter of another kind close to the nest. */
    @Nullable
    private static LivingEntity rival(ServerLevel level, Mob resident, BlockPos nest) {
        java.util.List<Mob> found = new java.util.ArrayList<>(MAX_RIVALS);
        level.getEntities(EntityTypeTest.forClass(Mob.class), new AABB(nest).inflate(WildNestRules.GUARDED, 8.0D,
                WildNestRules.GUARDED), mob -> mob.getType() != resident.getType() && EcosystemTie.wild(mob)
                        && mob.getType().builtInRegistryHolder().is(EcosystemTags.PREDATORS)
                        && !(mob instanceof EcosystemMember member && nest.equals(member.ecosystemTie().home())),
                found, MAX_RIVALS);
        Mob best = null;
        for (Mob mob : found) {
            if (resident.canAttack(mob) && (best == null || resident.distanceToSqr(mob) < resident.distanceToSqr(best))) {
                best = mob;
            }
        }
        return best;
    }

    /** Whether the chase of {@code target} goes on. */
    static boolean chaseGoesOn(LivingEntity target, BlockPos nest) {
        return target.isAlive() && !(target instanceof Player player && (player.isCreative() || player.isSpectator()))
                && !GalleryDisplays.isDisplay(target)
                && WildNestRules.chaseGoesOn(target.distanceToSqr(nest.getX() + 0.5D, target.getY(), nest.getZ() + 0.5D));
    }
}
