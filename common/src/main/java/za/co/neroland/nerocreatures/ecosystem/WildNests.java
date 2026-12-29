package za.co.neroland.nerocreatures.ecosystem;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.block.WildNestBlock;
import za.co.neroland.nerocreatures.block.WildNestBlockEntity;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.registry.ModBlocks;
import za.co.neroland.nerocreatures.spawn.CreatureSpawns;
import za.co.neroland.nerocreatures.spawn.SpawnRule;
import za.co.neroland.nerocreatures.world.CreatureGriefing;

/**
 * Where wild nests are and where new ones may be. A nest is founded now and then when the spawn sweep has
 * just placed a nesting creature, on natural ground, away from other nests, from the world spawn, from
 * claims and from anything a player has built.
 *
 * <p>The index lives in {@link WildBalance}, so {@link #nearest} answers without touching a chunk. A row whose
 * chunk happens to be loaded is checked before it is believed. Server thread only.
 */
public final class WildNests {

    /** Ground a nest may be founded on. */
    public static final TagKey<Block> GROUND = tag("wild_nest_ground");
    /** Blocks that mean somebody lives here: no nest is founded close to one. */
    public static final TagKey<Block> PLAYER_BUILT = tag("player_built");
    /** Wood of living trees, strong enough to carry a nest. Empty without a mod that has such trees. */
    public static final TagKey<Block> BOUGHS = tag("wild_nest_boughs");

    /** How far below a flying creature the ground is looked for. */
    private static final int GROUND_SEARCH = 6;
    private static final int CLEAR_SIDE = 5;
    private static final int CLEAR_DOWN = 2;
    private static final int CLEAR_UP = 3;

    private WildNests() {
    }

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, path));
    }

    /** The nearest wild nest within {@code radius} blocks on the map, without loading a chunk. */
    public static Optional<BlockPos> nearest(ServerLevel level, BlockPos from, int radius) {
        return Optional.ofNullable(nearestEntry(level, from, radius)).map(WildBalance.NestEntry::pos);
    }

    /** As {@link #nearest}, with the species. */
    @Nullable
    public static WildBalance.NestEntry nearestEntry(ServerLevel level, BlockPos from, int radius) {
        WildBalance data = WildBalance.get(level);
        WildBalance.NestEntry found = data.nearestNest(from, radius);
        // A nest that went without a word (a structure block, a fill command) is dropped when it is noticed.
        while (found != null && gone(level, found.pos())) {
            data.removeNest(found.pos());
            found = data.nearestNest(from, radius);
        }
        return found;
    }

    private static boolean gone(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null
                && !(chunk.getBlockEntity(pos) instanceof WildNestBlockEntity nest && nest.species() != null);
    }

    /** The living nest at {@code pos}, or null when there is none or its chunk is not loaded. */
    @Nullable
    static WildNestBlockEntity loaded(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return chunk != null && chunk.getBlockEntity(pos) instanceof WildNestBlockEntity nest
                && nest.species() != null ? nest : null;
    }

    public static int count(ServerLevel level) {
        return WildBalance.get(level).nests().size();
    }

    /** The spawn sweep has just placed {@code creatureId} at {@code pos}: does it settle down here? */
    public static void maybeFound(ServerLevel level, BlockPos pos, String creatureId, RandomSource random) {
        NestSpecies species = NestSpecies.of(creatureId);
        if (species == null || !NeroCreaturesConfig.WILD_NESTS.get()
                || random.nextDouble() >= NeroCreaturesConfig.WILD_NEST_CHANCE.get()) {
            return;
        }
        WildBalance data = WildBalance.get(level);
        if (!WildNestRules.mayFound(true, 0.0D, 1.0D, data.nests().size(), NeroCreaturesConfig.MAX_WILD_NESTS.get(),
                data.nearestNest(pos, WildNestRules.SPACING) != null)) {
            return;
        }
        BlockPos site = site(level, pos);
        if (site != null && farFromHome(level, site) && mayPlace(level, site, species)) {
            found(level, site, species, 1 + random.nextInt(2));
        }
    }

    /** Free ground at or a little under {@code pos}, or null. */
    @Nullable
    static BlockPos site(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int i = 0; i <= GROUND_SEARCH; i++) {
            BlockState here = level.getBlockState(at);
            boolean free = here.isAir() || here.canBeReplaced() && here.getFluidState().isEmpty();
            if (!free) {
                return null;
            }
            BlockPos below = at.below();
            BlockState ground = level.getBlockState(below);
            if (ground.is(GROUND) && ground.isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
                return at.immutable();
            }
            at.move(0, -1, 0);
        }
        return null;
    }

    /**
     * A creature that lives in this country may settle on the living wood under {@code site}. The rules of every
     * wild nest hold but one: people may live close by, because a grove usually has somebody who tends it.
     */
    public static boolean settleInTree(ServerLevel level, BlockPos site) {
        WildBalance data = WildBalance.get(level);
        if (!WildNestRules.mayFound(NeroCreaturesConfig.WILD_NESTS.get(), 0.0D, 1.0D, data.nests().size(),
                NeroCreaturesConfig.MAX_WILD_NESTS.get(), data.nearestNest(site, WildNestRules.SPACING) != null)
                || !level.isLoaded(site) || !level.getBlockState(site).isAir()) {
            return false;
        }
        BlockPos below = site.below();
        BlockState bough = level.getBlockState(below);
        if (!bough.is(BOUGHS) || !bough.isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
                || !openCountry(level, site)) {
            return false;
        }
        NestSpecies species = treeSpecies(level, site);
        return species != null && mayPlace(level, site, species) && found(level, site, species, 1);
    }

    /** Who nests on a tree here: a creature of this country, or a Lumen Moth in the overworld. */
    @Nullable
    private static NestSpecies treeSpecies(ServerLevel level, BlockPos site) {
        if (level.dimension() == Level.OVERWORLD) {
            return NeroCreaturesConfig.OVERWORLD_SPAWNS.get() ? NestSpecies.of("lumen_moth") : null;
        }
        for (SpawnRule rule : CreatureSpawns.rules()) {
            NestSpecies species = NestSpecies.of(rule.creatureId());
            if (species != null && species.inTrees() && rule.matches(level, site, level.getRandom())) {
                return species;
            }
        }
        return null;
    }

    private static boolean farFromHome(ServerLevel level, BlockPos site) {
        if (!openCountry(level, site)) {
            return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(site.getX() >> 4, site.getZ() >> 4);
        return chunk != null && chunk.getInhabitedTime() < WildNestRules.LIVED_IN_TICKS && untouched(level, site);
    }

    /** Neither claimed nor close to the world spawn. */
    private static boolean openCountry(ServerLevel level, BlockPos site) {
        if (ClaimChecks.isProtected(level, site)) {
            return false;
        }
        int protection = level.getServer() instanceof DedicatedServer dedicated ? dedicated.spawnProtectionRadius() : 0;
        BlockPos spawn = worldSpawn(level);
        return spawn == null || WildNestRules.awayFromSpawn(site.getX() - spawn.getX(), site.getZ() - spawn.getZ(),
                protection);
    }

    /** The world's spawn point when it lies in this dimension. */
    @Nullable
    private static BlockPos worldSpawn(ServerLevel level) {
        //? if >=1.21.9 {
        var spawn = level.getServer().getRespawnData();
        return spawn.dimension() == level.dimension() ? spawn.pos() : null;
        //?} else {
        /*return level.dimension() == Level.OVERWORLD ? level.getSharedSpawnPos() : null;
        *///?}
    }

    /** Whether nothing a player placed stands close by. Reads loaded blocks only. */
    private static boolean untouched(ServerLevel level, BlockPos site) {
        for (int dx = -CLEAR_SIDE; dx <= CLEAR_SIDE; dx += CLEAR_SIDE * 2) {
            for (int dz = -CLEAR_SIDE; dz <= CLEAR_SIDE; dz += CLEAR_SIDE * 2) {
                if (!level.isLoaded(site.offset(dx, 0, dz))) {
                    return false;
                }
            }
        }
        for (BlockPos at : BlockPos.betweenClosed(site.offset(-CLEAR_SIDE, -CLEAR_DOWN, -CLEAR_SIDE),
                site.offset(CLEAR_SIDE, CLEAR_UP, CLEAR_SIDE))) {
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && (state.hasBlockEntity() || state.is(PLAYER_BUILT))) {
                return false;
            }
        }
        return true;
    }

    /** The world-change rules every creature follows, asked for a creature of the nesting species. */
    private static boolean mayPlace(ServerLevel level, BlockPos site, NestSpecies species) {
        if (species.type() == null
                || !(species.type().create(level, EntitySpawnReason.NATURAL) instanceof Mob builder)) {
            return false;
        }
        builder.snapTo(site.getX() + 0.5D, site.getY(), site.getZ() + 0.5D, 0.0F, 0.0F);
        // Never added to the world: it only stands for "who does this" in the loader's place event.
        return CreatureGriefing.mayAlter(level, builder, site, NeroCreaturesConfig.WILD_NESTS,
                CreatureGriefing.Change.PLACE, state(species, 0));
    }

    private static BlockState state(NestSpecies species, int eggs) {
        return ModBlocks.WILD_NEST.get().defaultBlockState().setValue(WildNestBlock.LOOK, species.look())
                .setValue(WildNestBlock.EGGS, eggs);
    }

    /** Builds a nest at {@code site} without asking. The command and {@link #maybeFound} come here. */
    public static boolean found(ServerLevel level, BlockPos site, NestSpecies species, int eggs) {
        if (!WildBalance.get(level).hasRoomForNest() || !level.setBlock(site, state(species, eggs), Block.UPDATE_ALL)
                || !(level.getBlockEntity(site) instanceof WildNestBlockEntity nest)) {
            return false;
        }
        nest.found(species, level.getGameTime());
        return WildBalance.get(level).addNest(site, species.id());
    }

    /** A nest was broken: it is off the map and its side of the balance pays for it. */
    public static void destroyed(ServerLevel level, BlockPos pos, NestSpecies species) {
        WildBalance.get(level).removeNest(pos);
        WildBalance.lower(level, pos, species.side(), BalanceRules.NEST_DESTROYED);
    }
}
