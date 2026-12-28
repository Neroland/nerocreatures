package za.co.neroland.nerocreatures.ecosystem;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.progression.CreatureMilestones;
import za.co.neroland.nerocreatures.spawn.CreatureCensus;

/**
 * One dimension's migrating herds. Each is a record that walks its round second by second, also with nobody
 * near ({@link MigratingHerd}, {@link MigrationRules}); with a player close by its animals stand in the world,
 * and once everybody has gone they are back in the record.
 *
 * <p>World data only: a herd's species, numbers, place and round. No player is stored, and none is logged.
 * No chunk is ever loaded for a herd: biomes are asked of the world generator, blocks only where a player has
 * the ground loaded already.
 *
 * <p>Cost per level and second: one step of arithmetic and one biome sample per herd (a handful), a walk over
 * the players, and at most {@value #APPEAR_PER_PASS} animals placed.
 */
public final class MigratingHerds extends SavedData {

    public static final String NAME = NeroCreaturesCommon.MOD_ID + ":herds";

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "herds");

    public static final SavedDataType<MigratingHerds> TYPE = SavedDataCompat.type(ID, MigratingHerds::new, codec());

    private static final int APPEAR_PER_PASS = 4;
    /** A new herd is looked for this often (in steps). */
    private static final int FOUND_STEPS = 30;
    /** Nobody within this range of a straggler: it is taken back to its herd. */
    private static final double UNSEEN_RANGE = 48.0D;
    /** Herds in one dimension however they were started; the setting ends well below. */
    private static final int COMMAND_CAP = 32;
    /** Grazers worse off than this found no new herd. */
    private static final double FOUNDING_GRAZERS = 30.0D;

    private final List<MigratingHerd> herds = new ArrayList<>();
    private int nextId;
    /** Steps since the server started. Not saved. */
    private int steps;

    public MigratingHerds() {
    }

    private static Codec<MigratingHerds> codec() {
        return RecordCodecBuilder.create(i -> i.group(
                MigratingHerd.CODEC.listOf().optionalFieldOf("herds", List.of()).forGetter(MigratingHerds::settled),
                Codec.INT.optionalFieldOf("next_id", 1).forGetter(data -> data.nextId))
                .apply(i, MigratingHerds::load));
    }

    private static MigratingHerds load(List<MigratingHerd> herds, int nextId) {
        MigratingHerds data = new MigratingHerds();
        for (MigratingHerd herd : herds) {
            if (herd.sound()) {
                data.herds.add(herd);
            }
        }
        data.nextId = nextId;
        return data;
    }

    /** The herds as they are saved: every animal that is out has been accounted for first. */
    private List<MigratingHerd> settled() {
        this.herds.forEach(MigratingHerd::settle);
        return this.herds.stream().filter(herd -> !herd.ledger().empty()).toList();
    }

    public static MigratingHerds get(ServerLevel level) {
        return SavedDataRecovery.get(level, TYPE, MigratingHerds::new, NAME);
    }

    public static int count(ServerLevel level) {
        return get(level).herds.size();
    }

    /** Where a herd is and which way it goes, for the Field Scanner's report. */
    record Sighting(HerdSpecies species, double x, double z, boolean grazing, Bearings.Wind heading) {
    }

    @Nullable
    static Sighting nearest(ServerLevel level, double x, double z, double radius) {
        MigratingHerd best = null;
        for (MigratingHerd herd : get(level).herds) {
            if (herd.distanceSqr(x, z) <= radius * radius
                    && (best == null || herd.distanceSqr(x, z) < best.distanceSqr(x, z))) {
                best = herd;
            }
        }
        HerdSpecies species = best == null ? null : HerdSpecies.of(best.species());
        return species == null ? null : new Sighting(species, best.x(), best.z(), best.grazing(),
                Bearings.wind(best.goal().x() - best.x(), best.goal().z() - best.z()));
    }

    // --- the clock -------------------------------------------------------------------------

    /** Every {@link MigrationRules#STEP_TICKS} ticks. */
    static void tick(ServerLevel level) {
        MigratingHerds data = get(level);
        if (!NeroCreaturesConfig.MIGRATING_HERDS.get()) {
            data.foldAll();
            return;
        }
        data.steps++;
        if (data.steps % FOUND_STEPS == 0) {
            data.maybeFound(level);
        }
        if (data.herds.isEmpty()) {
            return;
        }
        long today = WildBalance.day(level);
        for (Iterator<MigratingHerd> it = data.herds.iterator(); it.hasNext();) {
            MigratingHerd herd = it.next();
            herd.settle();
            if (herd.ledger().empty()) {
                it.remove();
                continue;
            }
            if (herd.newDay(today)) {
                herd.ledger().day(MigrationRules.birth(herd.ledger().total(), NeroCreaturesConfig.HERD_SIZE_MAX.get(),
                        WildBalance.levelsAt(level, BlockPos.containing(herd.x(), level.getSeaLevel(), herd.z()))
                                .grazers()));
            }
            herd.step((x, z) -> passable(level, x, z));
            data.show(level, herd);
        }
        data.setDirty();
    }

    private void foldAll() {
        for (MigratingHerd herd : this.herds) {
            if (herd.hasMembers()) {
                herd.foldAway(mob -> true);
                this.setDirty();
            }
        }
    }

    // --- in and out of sight ---------------------------------------------------------------

    private void show(ServerLevel level, MigratingHerd herd) {
        if (herd.hasMembers()) {
            herd.foldAway(mob -> !level.isPositionEntityTicking(mob.blockPosition())
                    || !playerWithin(level, mob.getX(), mob.getZ(), MigrationRules.HIDE_RANGE)
                    || herd.distanceSqr(mob.getX(), mob.getZ()) > MigrationRules.STRAY_RANGE * MigrationRules.STRAY_RANGE
                            && !playerWithin(level, mob.getX(), mob.getZ(), UNSEEN_RANGE));
            seen(level, herd);
        }
        if (herd.ledger().stored() == 0 || !playerWithin(level, herd.x(), herd.z(), MigrationRules.SHOW_RANGE)) {
            return;
        }
        HerdSpecies species = HerdSpecies.of(herd.species());
        EntityType<?> type = species == null ? null : species.type();
        if (type == null) {
            return;
        }
        int first = herd.ledger().out();
        for (int i = 0; i < APPEAR_PER_PASS && herd.ledger().stored() > 0; i++) {
            double[] place = MigrationRules.place(first + i);
            appear(level, herd, type, herd.x() + place[0], herd.z() + place[1]);
        }
    }

    private static void appear(ServerLevel level, MigratingHerd herd, EntityType<?> type, double x, double z) {
        BlockPos column = BlockPos.containing(x, level.getSeaLevel(), z);
        if (!level.isLoaded(column) || !level.isPositionEntityTicking(column)
                || playerWithin(level, x, z, MigrationRules.APPEAR_CLEAR)) {
            return;
        }
        BlockPos at = new BlockPos(column.getX(),
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ()), column.getZ());
        if (!CreatureCensus.dimensionHasRoom(level) || !CreatureCensus.chunkHasRoom(level, at)
                || !SpawnPlacements.isSpawnPositionOk(type, level, at)
                || !level.noCollision(type.getSpawnAABB(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D))
                || !(type.create(level, EntitySpawnReason.BREEDING) instanceof Mob mob)) {
            return;
        }
        boolean young = herd.ledger().nextIsYoung();
        mob.snapTo(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, level.getRandom().nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.BREEDING, null);
        if (mob instanceof AgeableMob ageable) {
            ageable.setBaby(young);
        }
        if (!herd.add(mob, young)) {
            return;
        }
        if (level.addFreshEntity(mob)) {
            CreatureCensus.noteSpawned(level, false);
        } else {
            herd.giveUp(mob);
        }
    }

    private static void seen(ServerLevel level, MigratingHerd herd) {
        double near = MigrationRules.SEEN_RANGE + MigrationRules.STRAY_RANGE;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || herd.distanceSqr(player.getX(), player.getZ()) > near * near) {
                continue;
            }
            for (Mob mob : herd.mobs()) {
                if (mob.distanceToSqr(player) <= MigrationRules.SEEN_RANGE * MigrationRules.SEEN_RANGE) {
                    CreatureMilestones.record(player, CreatureMilestones.FIRST_HERD_SEEN);
                    break;
                }
            }
        }
    }

    private static boolean playerWithin(ServerLevel level, double x, double z, double range) {
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - x;
            double dz = player.getZ() - z;
            if (!player.isSpectator() && dx * dx + dz * dz <= range * range) {
                return true;
            }
        }
        return false;
    }

    // --- new herds -------------------------------------------------------------------------

    private void maybeFound(ServerLevel level) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty() || this.herds.size() >= NeroCreaturesConfig.MAX_HERDS.get()
                || !NeroCreaturesConfig.SPAWNS_ENABLED.get()) {
            return;
        }
        ServerPlayer player = players.get(level.getRandom().nextInt(players.size()));
        if (player.isSpectator() || level.getRandom().nextBoolean()) {
            return;
        }
        // Somewhere over the next rise, not on top of whoever is exploring.
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
        double out = 60.0D + level.getRandom().nextDouble() * 60.0D;
        int x = (int) Math.floor(player.getX() + Math.cos(angle) * out);
        int z = (int) Math.floor(player.getZ() + Math.sin(angle) * out);
        HerdSpecies species = HerdSpecies.in(biome(level, x, z));
        if (species == null || this.herdNear(x, z)
                || WildBalance.levelsAt(level, new BlockPos(x, 0, z)).grazers() < FOUNDING_GRAZERS) {
            return;
        }
        this.found(level, species, x, z, (sx, sz) -> biome(level, sx, sz).is(species.country())
                && passable(level, sx, sz));
    }

    private boolean herdNear(int x, int z) {
        double spacing = MigrationRules.HERD_SPACING;
        return this.herds.stream().anyMatch(herd -> herd.distanceSqr(x, z) < spacing * spacing);
    }

    private boolean found(ServerLevel level, HerdSpecies species, int x, int z, MigrationRules.Ground ground) {
        Random random = new Random(level.getRandom().nextLong());
        List<MigrationRules.Stop> stops = MigrationRules.round(x, z, ground, random);
        if (species.type() == null || stops.isEmpty()) {
            return false;
        }
        int size = MigrationRules.startSize(NeroCreaturesConfig.HERD_SIZE_MAX.get(), random);
        int young = size / 4;
        this.herds.add(new MigratingHerd(this.nextId++, species.id(), size - young, young, stops.get(0).x(),
                stops.get(0).z(), stops, 1, 0, WildBalance.day(level)));
        this.setDirty();
        return true;
    }

    /** The operator command: a herd that starts at {@code pos}, in whatever country this is. */
    public static boolean foundAt(ServerLevel level, HerdSpecies species, BlockPos pos) {
        MigratingHerds data = get(level);
        return data.herds.size() < COMMAND_CAP
                && data.found(level, species, pos.getX(), pos.getZ(), (x, z) -> passable(level, x, z));
    }

    // --- the map, without loading any of it ------------------------------------------------

    private static boolean passable(ServerLevel level, int x, int z) {
        if (!level.getWorldBorder().isWithinBounds((double) x, (double) z)) {
            return false;
        }
        Holder<Biome> biome = biome(level, x, z);
        return !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_DEEP_OCEAN);
    }

    /** The biome the world generator puts here, near sea level. Reads no chunk. */
    private static Holder<Biome> biome(ServerLevel level, int x, int z) {
        //? if >=26.4 {
        return level.getUncachedBiome(x, level.getSeaLevel(), z);
        //?} else {
        /*return level.getUncachedNoiseBiome(x >> 2, level.getSeaLevel() >> 2, z >> 2);
        *///?}
    }
}
