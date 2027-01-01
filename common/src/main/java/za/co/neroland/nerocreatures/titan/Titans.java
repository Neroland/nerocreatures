package za.co.neroland.nerocreatures.titan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;

import za.co.neroland.nerolandcore.event.ThresholdEvents;
import za.co.neroland.nerolandcore.progression.ProgressionGates;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.bestiary.BestiaryProgress;
import za.co.neroland.nerocreatures.boss.BossContributionState;
import za.co.neroland.nerocreatures.boss.BossRewards;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.entity.titan.TitanEntity;
import za.co.neroland.nerocreatures.item.FieldReport;
import za.co.neroland.nerocreatures.link.CreatureLinkEvents;
import za.co.neroland.nerocreatures.progression.CreatureDeeds;
import za.co.neroland.nerocreatures.progression.CreatureMilestones;
import za.co.neroland.nerocreatures.registry.ModEntities;

/**
 * Runs the titans: at most one a world, kept in {@link TitanState}. Here it arrives, wanders while nobody
 * is near, gets a body when somebody is, is hunted, falls, and is followed by the next one.
 *
 * <p><b>Cost.</b> One pass a second over the levels, a map lookup each when there is nothing to do. It
 * never loads a chunk: a titan nobody is near is a few numbers that move every ten seconds.
 *
 * <p><b>Players.</b> The book, the log and the events never name or place one. Damage is written down only
 * for a hunt that a Hunt Horn called, in the same store and by the same rules as a summoned boss fight.
 *
 * <p>Server thread only.
 */
public final class Titans {

    /** Threshold channel: a titan fell. Scope is the dimension id and nothing else. */
    public static final Identifier FELLED_CHANNEL =
            Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "titan_felled");

    private static final int ROAM_SECONDS = 10;
    private static final int ARRIVE_SECONDS = 5;
    /** A titan no player could ever meet turns back towards where people are. */
    private static final double STRAY_RANGE = 900.0D;

    private static final Map<String, TitanHunt> HUNTS = new HashMap<>();
    private static final Map<String, Integer> UNSEEN = new HashMap<>();
    private static int ticks;
    private static boolean staleRowsDropped;

    private Titans() {
    }

    /** Called once from common init. */
    public static void init() {
        FieldReport.register(Titans::tracks);
    }

    /** A new server: nothing from the last one may live on. */
    public static void reset() {
        HUNTS.clear();
        UNSEEN.clear();
        ticks = 0;
        staleRowsDropped = false;
    }

    public static void serverTick(MinecraftServer server) {
        if (++ticks % 20 != 0) {
            return;
        }
        if (!staleRowsDropped) {
            staleRowsDropped = true;
            // Hunts live in memory. Rows left by a server that stopped in the middle of one go now.
            BossContributionState rows = BossContributionState.get(server);
            if (rows.discardAll(Titans::isTitanId)) {
                rows.backupNow(server);
            }
        }
        TitanState state = TitanState.get(server);
        int second = ticks / 20;
        boolean enabled = NeroCreaturesConfig.TITANS_ENABLED.get();
        for (ServerLevel level : server.getAllLevels()) {
            try {
                second(level, state.ledger(), second, enabled);
            } catch (RuntimeException e) {
                // One world's titan must never stop the server's tick or another world's.
                NeroCreaturesCommon.LOGGER.warn("[NeroCreatures] The titan of a world was skipped this second: {}",
                        e.getClass().getSimpleName());
            }
        }
        state.settle();
    }

    private static void second(ServerLevel level, TitanLedger ledger, int second, boolean enabled) {
        String world = world(level);
        Optional<TitanLedger.Titan> known = ledger.titan(world);
        TitanEntity body = body(level, ledger).orElse(null);
        if (!enabled) {
            if (body != null) {
                fold(level, ledger, body);
            }
            endHunt(level, false);
            return;
        }
        if (known.isEmpty()) {
            if (!level.players().isEmpty() && second % ARRIVE_SECONDS == 0) {
                arrive(level, ledger, world);
            }
            return;
        }
        TitanLedger.Titan titan = known.get();
        double nearest = nearestSqr(level, titan.x(), titan.z());
        if (body == null) {
            if (TitanRules.appears(nearest)) {
                body = embody(level, ledger, titan);
            }
            if (body == null && second % ROAM_SECONDS == 0) {
                ledger.update(world, roam(level, titan, ROAM_SECONDS * 20L));
            }
        } else {
            report(level, body);
            int unseen = TitanRules.outOfSight(nearest) ? UNSEEN.merge(world, 1, Integer::sum) : 0;
            if (unseen == 0) {
                UNSEEN.remove(world);
            }
            if (unseen >= TitanRules.FOLD_SECONDS || !level.isPositionEntityTicking(body.blockPosition())) {
                fold(level, ledger, body);
            }
        }
        TitanHunt hunt = HUNTS.get(world);
        if (hunt != null) {
            TitanLedger.Titan now = ledger.titan(world).orElse(titan);
            if (!hunt.second(level, now.x(), now.z(), (float) now.health())) {
                endHunt(level, true);
            }
        }
    }

    // --- coming ------------------------------------------------------------------------

    private static void arrive(ServerLevel level, TitanLedger ledger, String world) {
        long now = level.getGameTime();
        if (level.dimensionType().hasCeiling()) {
            return;
        }
        Optional<Long> due = ledger.returnAt(world);
        if (due.isEmpty()) {
            ledger.setReturn(world, now + TitanRules.FIRST_ARRIVAL_TICKS);
            return;
        }
        if (now < due.get()) {
            return;
        }
        RandomSource random = level.getRandom();
        ServerPlayer player = level.players().get(random.nextInt(level.players().size()));
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double far = TitanRules.ARRIVE_MIN + random.nextInt(TitanRules.ARRIVE_MAX - TitanRules.ARRIVE_MIN);
        double x = player.getX() + Math.cos(angle) * far;
        double z = player.getZ() + Math.sin(angle) * far;
        TitanSpecies species = speciesFor(level, x, z);
        if (species != null && !TitanGround.closed(level, x, z)) {
            ledger.arrive(world, TitanLedger.Titan.fresh(species, x, z, random.nextFloat() * 360.0F - 180.0F));
        }
    }

    /** The titan that belongs in this place, or none. A place two of them like gets either. */
    @Nullable
    private static TitanSpecies speciesFor(ServerLevel level, double x, double z) {
        Holder<Biome> biome = level.getBiome(BlockPos.containing(x, level.getSeaLevel() + 8, z));
        List<TitanSpecies> fits = new ArrayList<>(3);
        for (TitanSpecies species : TitanSpecies.values()) {
            if (biome.is(habitat(species))) {
                fits.add(species);
            }
        }
        return fits.isEmpty() ? null : fits.get(level.getRandom().nextInt(fits.size()));
    }

    /** {@code #nerocreatures:titan/<species>}: the biomes it arrives in. It may wander on from there. */
    public static TagKey<Biome> habitat(TitanSpecies species) {
        return TagKey.create(Registries.BIOME,
                Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "titan/" + species.id()));
    }

    // --- wandering while nobody is near ---------------------------------------------------

    private static TitanLedger.Titan roam(ServerLevel level, TitanLedger.Titan titan, long passed) {
        TitanLedger.Titan rested = HUNTS.containsKey(world(level)) ? titan : titan.rested(level.getGameTime(), passed);
        if (level.players().isEmpty()) {
            return rested;
        }
        RandomSource random = level.getRandom();
        float heading = rested.heading() + (random.nextFloat() - 0.5F) * 20.0F;
        ServerPlayer nearest = nearest(level, rested.x(), rested.z());
        if (nearest != null) {
            double dx = nearest.getX() - rested.x();
            double dz = nearest.getZ() - rested.z();
            if (dx * dx + dz * dz > STRAY_RANGE * STRAY_RANGE) {
                heading = TitanRules.turn(heading, TitanRules.headingTo(dx, dz), 25.0F);
            }
        }
        double far = rested.species().speed() * passed * 0.5D;
        int side = random.nextBoolean() ? 1 : -1;
        for (int i = -1; i < TitanRules.DETOURS; i++) {
            float way = TitanRules.wrap(i < 0 ? heading : heading + TitanRules.detour(i, side));
            double x = TitanRules.worldX(rested.x(), way, far, 0.0D);
            double z = TitanRules.worldZ(rested.z(), way, far, 0.0D);
            if (!TitanGround.closed(level, x, z)) {
                return rested.at(x, z, way);
            }
        }
        return rested;
    }

    // --- the body -----------------------------------------------------------------------

    @Nullable
    private static TitanEntity embody(ServerLevel level, TitanLedger ledger, TitanLedger.Titan titan) {
        int ground = TitanGround.surface(level, titan.x(), titan.z());
        if (ground == TitanGround.UNKNOWN || !level.isPositionEntityTicking(BlockPos.containing(titan.x(), ground, titan.z()))) {
            return null;
        }
        TitanEntity body = type(titan.species()).create(level, EntitySpawnReason.EVENT);
        if (body == null) {
            return null;
        }
        body.takeOn(titan, ground);
        if (!ledger.embody(world(level), body.getUUID()) || !level.addFreshEntity(body)) {
            ledger.release(world(level), body.getUUID());
            return null;
        }
        return body;
    }

    /** The titan's body in this world, if it has one that is still there. */
    private static Optional<TitanEntity> body(ServerLevel level, TitanLedger ledger) {
        String world = world(level);
        Optional<UUID> id = ledger.body(world);
        if (id.isEmpty()) {
            return Optional.empty();
        }
        if (level.getEntity(id.get()) instanceof TitanEntity titan && titan.isAlive()) {
            return Optional.of(titan);
        }
        ledger.release(world, id.get());
        return Optional.empty();
    }

    /** The titan standing in this world right now. */
    public static Optional<TitanEntity> body(ServerLevel level) {
        return body(level, TitanState.get(level.getServer()).ledger());
    }

    private static void fold(ServerLevel level, TitanLedger ledger, TitanEntity body) {
        report(level, body);
        ledger.release(world(level), body.getUUID());
        UNSEEN.remove(world(level));
        body.discard();
    }

    /**
     * An entity nobody asked the book for (a spawn command, another mod) on its first tick. The world's only
     * titan if there is none, otherwise it may not stay.
     *
     * @return whether it is the titan now
     */
    public static boolean adopt(ServerLevel level, TitanEntity body) {
        TitanState state = TitanState.get(level.getServer());
        String world = world(level);
        Optional<UUID> now = state.ledger().body(world);
        if (now.isPresent() && now.get().equals(body.getUUID())) {
            return true;
        }
        if (!NeroCreaturesConfig.TITANS_ENABLED.get()) {
            return false;
        }
        TitanLedger.Titan fresh = TitanLedger.Titan.fresh(body.species(), body.getX(), body.getZ(), body.getYRot());
        if (!state.ledger().arrive(world, fresh)) {
            return false;
        }
        boolean taken = state.ledger().embody(world, body.getUUID());
        state.settle();
        return taken;
    }

    /** Writes what the body has become into the book. */
    public static void report(ServerLevel level, TitanEntity body) {
        TitanState state = TitanState.get(level.getServer());
        String world = world(level);
        if (state.ledger().body(world).filter(body.getUUID()::equals).isPresent() && body.isAlive()) {
            state.ledger().titan(world).ifPresent(old -> state.ledger().update(world, body.record(old)));
            state.settle();
        }
    }

    /** The entity left the world some other way than by falling: the titan lives on in the book. */
    public static void left(ServerLevel level, TitanEntity body) {
        TitanState.get(level.getServer()).ledger().release(world(level), body.getUUID());
    }

    // --- the hunt -----------------------------------------------------------------------

    /** What the horn found. {@code species} is null for {@link HuntRules.Answer#NOTHING}. */
    public record HornAnswer(HuntRules.Answer answer, @Nullable TitanSpecies species, double dx, double dz) {
    }

    /** Blows the horn at a place: calls the hunt when a titan is close, or tells where one is. */
    public static HornAnswer horn(ServerLevel level, double x, double z) {
        TitanLedger ledger = TitanState.get(level.getServer()).ledger();
        String world = world(level);
        body(level, ledger).ifPresent(body -> report(level, body));
        TitanLedger.Titan titan = NeroCreaturesConfig.TITANS_ENABLED.get() ? ledger.titan(world).orElse(null) : null;
        double dx = titan == null ? 0.0D : titan.x() - x;
        double dz = titan == null ? 0.0D : titan.z() - z;
        HuntRules.Answer answer = HuntRules.answer(titan != null, ledger.body(world).isPresent(), HUNTS.containsKey(world),
                Math.sqrt(dx * dx + dz * dz));
        if (titan == null || answer == HuntRules.Answer.NOTHING) {
            return new HornAnswer(HuntRules.Answer.NOTHING, null, 0.0D, 0.0D);
        }
        if (answer == HuntRules.Answer.CALL) {
            TitanHunt hunt = new TitanHunt(titan.species(), type(titan.species()).getDescription());
            HUNTS.put(world, hunt);
            hunt.second(level, titan.x(), titan.z(), (float) titan.health());
            for (ServerPlayer player : level.players()) {
                if (titan.distanceSqr(player.getX(), player.getZ()) <= HuntRules.BAR_RANGE * HuntRules.BAR_RANGE) {
                    player.sendSystemMessage(Component.translatable("hud.nerocreatures.titan.hunt_called",
                            type(titan.species()).getDescription()), true);
                }
            }
        }
        return new HornAnswer(answer, titan.species(), dx, dz);
    }

    public static boolean hunted(ServerLevel level) {
        return HUNTS.containsKey(world(level));
    }

    /** How many players have a share in the hunt here; 0 without a hunt. */
    public static int hunters(ServerLevel level) {
        TitanHunt hunt = HUNTS.get(world(level));
        return hunt == null ? 0 : BossContributionState.get(level.getServer()).participantCount(hunt.fight());
    }

    /** A player's hit landed. Written down only during a called hunt. */
    public static void hit(ServerLevel level, TitanEntity body, ServerPlayer player, float applied) {
        TitanHunt hunt = HUNTS.get(world(level));
        if (hunt != null && applied > 0.0F && isBody(level, body)) {
            BossContributionState.get(level.getServer()).record(hunt.fight(), id(body.species()), player.getUUID(), applied);
        }
    }

    /** It fights harder now: told to those who hunt it. */
    public static void phase(ServerLevel level, TitanEntity body, int phase) {
        TitanHunt hunt = HUNTS.get(world(level));
        if (hunt != null && isBody(level, body)) {
            CreatureLinkEvents.bossPhase(level, id(body.species()), phase + 1, TitanRules.PHASES, true,
                    BossContributionState.get(level.getServer()).participants(hunt.fight()));
        }
    }

    /** The titan died. Pays the hunters, sets the date for the next one and tells whoever listens. */
    public static void felled(ServerLevel level, TitanEntity body) {
        if (!isBody(level, body)) {
            return;
        }
        MinecraftServer server = level.getServer();
        String world = world(level);
        TitanState state = TitanState.get(server);
        state.ledger().fell(world, TitanRules.returnsAt(level.getGameTime(), NeroCreaturesConfig.TITAN_RETURN_DAYS.get()));
        state.settle();
        UNSEEN.remove(world);
        TitanHunt hunt = HUNTS.remove(world);
        List<BossContributionState.Share> shares = List.of();
        if (hunt != null) {
            hunt.end();
            shares = BossContributionState.get(server).resolve(hunt.fight());
            BossRewards.payOutTitan(level, body.position(), body.species(), shares);
            for (BossContributionState.Share share : shares) {
                if (share.fraction() > 0.0F) {
                    BestiaryProgress.noteBossShare(server, share.player(), body.getType());
                    CreatureDeeds.report(server, share.player(), CreatureDeeds.TITAN_FELLED);
                    ProgressionGates.open(server, share.player(), CreatureMilestones.FIRST_TITAN_HUNT);
                    ProgressionGates.open(server, share.player(), CreatureMilestones.titan(body.species()));
                }
            }
        }
        ThresholdEvents.fire(NeroCreaturesCommon.MOD_ID,
                new ThresholdEvents.ThresholdCrossing(FELLED_CHANNEL, world, 1L, 1L, true));
        CreatureLinkEvents.bossDefeated(level, id(body.species()), TitanRules.PHASES, hunt != null, shares);
    }

    private static void endHunt(ServerLevel level, boolean tell) {
        TitanHunt hunt = HUNTS.remove(world(level));
        if (hunt == null) {
            return;
        }
        hunt.end();
        List<UUID> joined = BossContributionState.get(level.getServer()).discard(hunt.fight());
        if (tell) {
            CreatureLinkEvents.fightEnded(level, id(hunt.species()), joined);
        }
    }

    /** A hunt going on, for the companion app's list of fights. */
    public record Hunt(UUID fight, Identifier titan, String dimension, int phase, float health) {
    }

    public static List<Hunt> hunts(MinecraftServer server) {
        TitanLedger ledger = TitanState.get(server).ledger();
        List<Hunt> out = new ArrayList<>(HUNTS.size());
        HUNTS.forEach((world, hunt) -> ledger.titan(world).ifPresent(titan -> out.add(new Hunt(hunt.fight(),
                id(titan.species()), world, TitanRules.phase(titan.health()) + 1, (float) titan.health()))));
        return out;
    }

    // --- operators ----------------------------------------------------------------------

    /** Puts a new titan at a place. False when the world has one already, or titans are off. */
    public static boolean summon(ServerLevel level, TitanSpecies species, double x, double z, float heading) {
        if (!NeroCreaturesConfig.TITANS_ENABLED.get()) {
            return false;
        }
        TitanState state = TitanState.get(level.getServer());
        if (!state.ledger().arrive(world(level), TitanLedger.Titan.fresh(species, x, z, heading))) {
            return false;
        }
        state.ledger().titan(world(level)).ifPresent(titan -> embody(level, state.ledger(), titan));
        state.settle();
        return true;
    }

    /** Takes the titan out of this world without a fall: no loot, no event. The next one comes as usual. */
    public static boolean remove(ServerLevel level) {
        TitanState state = TitanState.get(level.getServer());
        Optional<TitanEntity> body = body(level, state.ledger());
        boolean there = state.ledger().fell(world(level),
                TitanRules.returnsAt(level.getGameTime(), NeroCreaturesConfig.TITAN_RETURN_DAYS.get()));
        body.ifPresent(TitanEntity::discard);
        endHunt(level, true);
        state.settle();
        return there;
    }

    // --- tracks for the Field Scanner ------------------------------------------------------

    private static void tracks(ServerLevel level, BlockPos pos, java.util.function.Consumer<Component> out) {
        if (!NeroCreaturesConfig.TITANS_ENABLED.get()) {
            return;
        }
        TitanState.get(level.getServer()).ledger().titan(world(level)).ifPresent(titan -> {
            if (titan.distanceSqr(pos.getX(), pos.getZ()) <= HuntRules.TRACKS_RANGE * HuntRules.TRACKS_RANGE) {
                String way = TitanRules.compass(titan.x() - pos.getX(), titan.z() - pos.getZ());
                out.accept(Component.translatable(titan.species().flies() ? "hud.nerocreatures.titan.shadow"
                        : "hud.nerocreatures.titan.footprints", Component.translatable("hud.nerocreatures.titan.way." + way)));
            }
        });
    }

    // --- small things --------------------------------------------------------------------

    /** Whether the book knows {@code body} as this world's titan. */
    public static boolean isBody(ServerLevel level, TitanEntity body) {
        return TitanState.get(level.getServer()).ledger().body(world(level)).filter(body.getUUID()::equals).isPresent();
    }

    private static boolean isTitanId(String boss) {
        String prefix = NeroCreaturesCommon.MOD_ID + ":";
        return boss.startsWith(prefix) && TitanSpecies.isTitan(boss.substring(prefix.length()));
    }

    public static Identifier id(TitanSpecies species) {
        return Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, species.id());
    }

    public static EntityType<? extends TitanEntity> type(TitanSpecies species) {
        return switch (species) {
            case MOUNTAINBACK -> ModEntities.MOUNTAINBACK.get();
            case STILTSTRIDER -> ModEntities.STILTSTRIDER.get();
            case SKYRAFTER -> ModEntities.SKYRAFTER.get();
        };
    }

    private static String world(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    @Nullable
    private static ServerPlayer nearest(ServerLevel level, double x, double z) {
        ServerPlayer best = null;
        double bestSqr = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - x;
            double dz = player.getZ() - z;
            double sqr = dx * dx + dz * dz;
            if (!player.isSpectator() && sqr < bestSqr) {
                best = player;
                bestSqr = sqr;
            }
        }
        return best;
    }

    private static double nearestSqr(ServerLevel level, double x, double z) {
        ServerPlayer player = nearest(level, x, z);
        if (player == null) {
            return Double.MAX_VALUE;
        }
        double dx = player.getX() - x;
        double dz = player.getZ() - z;
        return dx * dx + dz * dz;
    }
}
