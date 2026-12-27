package za.co.neroland.nerocreatures.spawn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.entity.base.NeroCreatureEntity;
import za.co.neroland.nerocreatures.entity.tame.TameableCreature;
import za.co.neroland.nerocreatures.entity.titan.TitanEntity;

/**
 * Population accounting for the spawn caps — "how many NeroCreatures are alive here right now".
 *
 * <h2>Cost</h2>
 *
 * <p>Both counts are plain vanilla entity queries. Nothing here hooks entity add/remove, because
 * those hooks are loader-specific in 26.x and this mod's {@code common/} module must compile
 * against raw vanilla.
 *
 * <ul>
 *   <li><b>Per dimension</b> — a whole-level query, but <em>bounded</em>: it stops as soon as
 *       {@code cap + 1} matches have been found, so a runaway population costs no more than a
 *       healthy one. The result is cached for {@value #CACHE_TTL_TICKS} ticks per dimension, and
 *       the spawn sweep only runs every 40 ticks, so in practice this is roughly one query per
 *       dimension per sweep.</li>
 *   <li><b>Per chunk</b> — an AABB query bounded to a single chunk column, so it walks that one
 *       chunk's entity sections and nothing else. Only ever run at placement time.</li>
 * </ul>
 *
 * <p>Never call either from a per-tick loop. All counts are per {@link ServerLevel}; client levels
 * are never counted, since the client has no say in spawning.
 *
 * <h2>Two class roots, and why</h2>
 *
 * <p>Almost every creature in the mod is a {@link NeroCreatureEntity}, and being one is what makes a
 * mob visible here. The tameable pets are the exception: they derive from vanilla
 * {@link TamableAnimal} instead, because vanilla's owner storage and its four owner-aware goals are
 * only available on that branch (see {@code entity/tame/TameableCreature}). So both roots are
 * counted, and a wild pet is inside the population caps exactly like every other creature.
 *
 * <p>That costs one extra bounded query per dimension per sweep and one extra chunk query per
 * placement — and only when the first count has not already reached the cap, since the second query
 * is asked for the remaining budget and skipped entirely once there is none.
 *
 * <p>No player data of any kind passes through here (POPIA/GDPR).
 */
public final class CreatureCensus {

    /** How long a per-dimension count stays fresh, in ticks. */
    private static final int CACHE_TTL_TICKS = 20;

    /**
     * One cached census: every creature (up to the dimension cap) and, in the overworld, how many of
     * those belong to an {@linkplain SpawnRule#overworldCapped() overworld-capped} species.
     */
    private record Snapshot(long gameTime, int count, int overworldCapped) {
    }

    /** The overworld-capped entity types, resolved from the spawn table on first use. */
    @Nullable
    private static volatile Set<EntityType<?>> overworldCappedTypes;

    private static final Map<ResourceKey<Level>, Snapshot> PER_DIMENSION = new ConcurrentHashMap<>();

    private CreatureCensus() {
    }

    /**
     * How many NeroCreatures are currently loaded in this dimension, counted up to
     * {@code maxCreaturesPerDimension + 1} and cached for {@value #CACHE_TTL_TICKS} ticks. The
     * count is therefore accurate up to the cap and deliberately says nothing beyond it — the only
     * question anyone asks of it is "is there room?".
     */
    public static int inDimension(ServerLevel level) {
        return snapshot(level).count();
    }

    /**
     * How many overworld-capped creatures (Lumen Moth, Lode Tortoise, Static Swarm) are
     * loaded in the overworld. Counted inside the same cached query as {@link #inDimension}, so it
     * costs no extra entity scan; 0 in every other dimension. If the dimension cap stops the query
     * early the tally may be short, but then nothing spawns anyway.
     */
    public static int overworldCappedInDimension(ServerLevel level) {
        return snapshot(level).overworldCapped();
    }

    /**
     * Whether another overworld-capped creature may spawn here: always true outside the overworld,
     * and below {@code overworldSpawnCap} inside it. A cap of 0 means none.
     */
    public static boolean overworldHasRoom(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) {
            return true;
        }
        return OverworldSpawnRules.hasRoom(overworldCappedInDimension(level),
                NeroCreaturesConfig.OVERWORLD_SPAWN_CAP.get());
    }

    /**
     * Records one creature the spawner just placed, so the cached counts stay honest until the next
     * refresh (a group of three must not slip past a cap that the cached count says has room for one).
     */
    public static void noteSpawned(ServerLevel level, boolean overworldCapped) {
        PER_DIMENSION.computeIfPresent(level.dimension(), (key, s) -> new Snapshot(s.gameTime(),
                s.count() + 1,
                s.overworldCapped() + (overworldCapped && level.dimension() == Level.OVERWORLD ? 1 : 0)));
    }

    private static Snapshot snapshot(ServerLevel level) {
        int cap = NeroCreaturesConfig.MAX_CREATURES_PER_DIMENSION.get();
        long now = level.getGameTime();
        Snapshot cached = PER_DIMENSION.get(level.dimension());
        if (cached != null && now >= cached.gameTime() && now - cached.gameTime() < CACHE_TTL_TICKS) {
            return cached;
        }
        boolean overworld = level.dimension() == Level.OVERWORLD;
        Set<EntityType<?>> capped = overworld ? overworldCappedTypes() : Set.of();
        int[] cappedCount = new int[1];
        Predicate<Entity> tally = entity -> {
            if (za.co.neroland.nerocreatures.gallery.GalleryDisplays.isDisplay(entity) || entity instanceof TitanEntity) {
                return false; // gallery displays and titans never count toward any cap
            }
            if (!capped.isEmpty() && capped.contains(entity.getType())) {
                cappedCount[0]++;
            }
            return true;
        };
        int limit = cap + 1;
        List<NeroCreatureEntity> found = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(NeroCreatureEntity.class), tally::test, found, limit);
        int total = found.size();
        if (total < limit) {
            List<TameableCreature> pets = new ArrayList<>();
            level.getEntities(EntityTypeTest.forClass(TameableCreature.class), tally::test, pets,
                    limit - total);
            total += pets.size();
        }
        Snapshot fresh = new Snapshot(now, total, cappedCount[0]);
        PER_DIMENSION.put(level.dimension(), fresh);
        return fresh;
    }

    private static Set<EntityType<?>> overworldCappedTypes() {
        Set<EntityType<?>> cached = overworldCappedTypes;
        if (cached != null) {
            return cached;
        }
        Set<EntityType<?>> types = new HashSet<>();
        for (SpawnRule rule : CreatureSpawns.rules()) {
            if (rule.overworldCapped()) {
                EntityType<?> type = rule.type().get();
                if (type != null) {
                    types.add(type);
                }
            }
        }
        Set<EntityType<?>> resolved = Set.copyOf(types);
        overworldCappedTypes = resolved;
        return resolved;
    }

    /**
     * Whether the dimension is below {@code maxCreaturesPerDimension}. A cap of 0 means
     * "no NeroCreatures at all here".
     */
    public static boolean dimensionHasRoom(ServerLevel level) {
        int cap = NeroCreaturesConfig.MAX_CREATURES_PER_DIMENSION.get();
        return cap > 0 && inDimension(level) < cap;
    }

    /**
     * Whether the chunk containing {@code pos} is below {@code maxCreaturesPerChunk}. A cap of 0
     * means "no NeroCreatures in any chunk".
     */
    public static boolean chunkHasRoom(ServerLevel level, BlockPos pos) {
        int cap = NeroCreaturesConfig.MAX_CREATURES_PER_CHUNK.get();
        return cap > 0 && countInChunk(level, pos) < cap;
    }

    /** Counts loaded NeroCreatures in the chunk column containing {@code pos}. */
    public static int countInChunk(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = ChunkPos.containing(pos);
        int minY = level.getMinY();
        AABB box = new AABB(
                chunk.getMinBlockX(), minY, chunk.getMinBlockZ(),
                chunk.getMaxBlockX() + 1.0D, minY + level.getHeight(), chunk.getMaxBlockZ() + 1.0D);
        return level.getEntitiesOfClass(NeroCreatureEntity.class, box,
                        entity -> !(entity instanceof TitanEntity)
                                && !za.co.neroland.nerocreatures.gallery.GalleryDisplays.isDisplay(entity)).size()
                + level.getEntitiesOfClass(TameableCreature.class, box, entity -> !za.co.neroland.nerocreatures.gallery.GalleryDisplays.isDisplay(entity)).size();
    }

    /**
     * Invalidates the cached count for a dimension. Call after deliberately spawning a batch (an
     * event wave, a boss and its adds) so the next cap check sees them immediately.
     */
    public static void invalidate(ServerLevel level) {
        PER_DIMENSION.remove(level.dimension());
    }

    /** Drops every cached count — called when the engine sees a new server. */
    public static void reset() {
        PER_DIMENSION.clear();
    }
}
