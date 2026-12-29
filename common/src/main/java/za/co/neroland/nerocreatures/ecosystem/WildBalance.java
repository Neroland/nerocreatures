package za.co.neroland.nerocreatures.ecosystem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.entity.ai.shared.EcosystemTags;

/**
 * One dimension's living state: how its grazers and predators are doing, region by region
 * ({@link BalanceRules}), and where its wild nests are.
 *
 * <p><b>World data only.</b> A row is a region with two numbers, or a nest's place and species. Whether a
 * player had a hand in a death changes how much a level falls and is then forgotten; no player, name or time
 * of a visit is ever stored (POPIA/GDPR: there is nothing here to erase or export).
 *
 * <p>Regions are worked out lazily: a row remembers the day it was last written, and the days since are added
 * when it is read. Ordinary country has no row. Server thread only.
 */
public final class WildBalance extends SavedData {

    public static final String NAME = NeroCreaturesCommon.MOD_ID + ":ecosystem";

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "ecosystem");

    /** Ceiling on indexed nests, whatever the setting says. */
    private static final int MAX_NESTS = 256;

    private static final long DAY_TICKS = 24000L;

    public static final SavedDataType<WildBalance> TYPE = SavedDataCompat.type(ID, WildBalance::new, codec());

    private record Region(BalanceRules.Levels levels, long day) {
    }

    /** One wild nest: where it is and whose. */
    public record NestEntry(BlockPos pos, String species) {

        static final Codec<NestEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(NestEntry::pos),
                Codec.STRING.fieldOf("species").forGetter(NestEntry::species)).apply(i, NestEntry::new));
    }

    private record RegionRow(int x, int z, double grazers, double predators, long day) {

        static final Codec<RegionRow> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("x").forGetter(RegionRow::x),
                Codec.INT.fieldOf("z").forGetter(RegionRow::z),
                Codec.DOUBLE.fieldOf("grazers").forGetter(RegionRow::grazers),
                Codec.DOUBLE.fieldOf("predators").forGetter(RegionRow::predators),
                Codec.LONG.optionalFieldOf("day", 0L).forGetter(RegionRow::day)).apply(i, RegionRow::new));
    }

    private final Map<Long, Region> regions = new LinkedHashMap<>();
    private final Map<BlockPos, NestEntry> nests = new LinkedHashMap<>();

    public WildBalance() {
    }

    static Codec<WildBalance> codec() {
        return RecordCodecBuilder.create(i -> i.group(
                RegionRow.CODEC.listOf().optionalFieldOf("regions", List.of()).forGetter(WildBalance::regionRows),
                NestEntry.CODEC.listOf().optionalFieldOf("nests", List.of())
                        .forGetter(data -> List.copyOf(data.nests.values())))
                .apply(i, WildBalance::load));
    }

    private static WildBalance load(List<RegionRow> regions, List<NestEntry> nests) {
        WildBalance data = new WildBalance();
        for (RegionRow row : regions) {
            data.regions.put(BalanceRules.key(row.x(), row.z()),
                    new Region(new BalanceRules.Levels(row.grazers(), row.predators()), row.day()));
        }
        for (NestEntry nest : nests) {
            data.nests.put(nest.pos(), nest);
        }
        return data;
    }

    private List<RegionRow> regionRows() {
        List<RegionRow> rows = new ArrayList<>(this.regions.size());
        this.regions.forEach((key, region) -> rows.add(new RegionRow(BalanceRules.keyX(key), BalanceRules.keyZ(key),
                region.levels().grazers(), region.levels().predators(), region.day())));
        return rows;
    }

    public static WildBalance get(ServerLevel level) {
        return SavedDataRecovery.get(level, TYPE, WildBalance::new, NAME);
    }

    // --- balance ---------------------------------------------------------------------------

    public static boolean enabled() {
        return NeroCreaturesConfig.WILD_BALANCE.get();
    }

    static long day(ServerLevel level) {
        return level.getGameTime() / DAY_TICKS;
    }

    /** The levels at {@code pos} today. Ordinary while the feature is off. */
    public static BalanceRules.Levels levelsAt(ServerLevel level, BlockPos pos) {
        return enabled() ? get(level).levels(pos, day(level), recovery()) : BalanceRules.Levels.NORMAL;
    }

    private static double recovery() {
        return NeroCreaturesConfig.WILD_BALANCE_RECOVERY.get();
    }

    BalanceRules.Levels levels(BlockPos pos, long today, double perDay) {
        Region region = this.regions.get(keyOf(pos));
        return region == null ? BalanceRules.Levels.NORMAL
                : BalanceRules.afterDays(region.levels(), today - region.day(), perDay);
    }

    private static long keyOf(BlockPos pos) {
        return BalanceRules.key(BalanceRules.region(pos.getX()), BalanceRules.region(pos.getZ()));
    }

    /** Takes {@code amount} from one side of the region at {@code pos}. */
    public static void lower(ServerLevel level, BlockPos pos, BalanceRules.Side side, double amount) {
        if (enabled()) {
            get(level).lower(pos, side, amount, day(level), recovery());
        }
    }

    void lower(BlockPos pos, BalanceRules.Side side, double amount, long today, double perDay) {
        this.write(pos, this.levels(pos, today, perDay).minus(side, amount), today, perDay);
    }

    /** One good day of a grove of living trees at {@code pos}. See {@link BalanceRules#groveDay}. */
    public static void groveDay(ServerLevel level, BlockPos pos, double health) {
        if (enabled()) {
            get(level).groveDay(pos, health, day(level), recovery());
        }
    }

    void groveDay(BlockPos pos, double health, long today, double perDay) {
        BalanceRules.Levels before = this.levels(pos, today, perDay);
        BalanceRules.Levels after = BalanceRules.groveDay(before, health, perDay);
        if (!after.equals(before)) {
            this.write(pos, after, today, perDay);
        }
    }

    private void write(BlockPos pos, BalanceRules.Levels levels, long today, double perDay) {
        long key = keyOf(pos);
        this.regions.remove(key);
        if (this.regions.size() >= BalanceRules.MAX_REGIONS) {
            this.forgetOrdinary(today, perDay);
        }
        // Written last, so the map runs from the longest untouched region to the newest.
        this.regions.put(key, new Region(levels, today));
        this.setDirty();
    }

    /** Makes room: every region that is back to ordinary goes, else the longest untouched one. */
    private void forgetOrdinary(long today, double perDay) {
        this.regions.values().removeIf(region ->
                BalanceRules.afterDays(region.levels(), today - region.day(), perDay).nearBaseline());
        while (this.regions.size() >= BalanceRules.MAX_REGIONS) {
            this.regions.remove(this.regions.keySet().iterator().next());
        }
    }

    int regionCount() {
        return this.regions.size();
    }

    /** The side a creature stands on, or null when it plays no part in the balance. */
    @Nullable
    public static BalanceRules.Side sideOf(EntityType<?> type) {
        if (type.builtInRegistryHolder().is(EcosystemTags.PREDATORS)) {
            return BalanceRules.Side.PREDATORS;
        }
        return type.builtInRegistryHolder().is(EcosystemTags.PREY_GRAZERS)
                || type.builtInRegistryHolder().is(EcosystemTags.PREY_MOTHS) ? BalanceRules.Side.GRAZERS : null;
    }

    /** What the spawn sweep multiplies a creature's weight by, given the levels where it looks. */
    public static double spawnFactor(BalanceRules.Levels levels, EntityType<?> type) {
        BalanceRules.Side side = sideOf(type);
        return side == null ? 1.0D : BalanceRules.spawnFactor(levels, side);
    }

    // --- nests -----------------------------------------------------------------------------

    public Collection<NestEntry> nests() {
        return Collections.unmodifiableCollection(this.nests.values());
    }

    boolean hasRoomForNest() {
        return this.nests.size() < MAX_NESTS;
    }

    boolean addNest(BlockPos pos, String species) {
        if (this.nests.size() >= MAX_NESTS) {
            return false;
        }
        BlockPos at = pos.immutable();
        this.nests.put(at, new NestEntry(at, species));
        this.setDirty();
        return true;
    }

    void removeNest(BlockPos pos) {
        if (this.nests.remove(pos) != null) {
            this.setDirty();
        }
    }

    /** The nearest indexed nest within {@code radius} blocks on the map (height does not count). */
    @Nullable
    NestEntry nearestNest(BlockPos from, int radius) {
        NestEntry best = null;
        double bestSqr = (double) radius * radius;
        for (NestEntry nest : this.nests.values()) {
            double dx = nest.pos().getX() - from.getX();
            double dz = nest.pos().getZ() - from.getZ();
            double sqr = dx * dx + dz * dz;
            if (sqr <= bestSqr) {
                best = nest;
                bestSqr = sqr;
            }
        }
        return best;
    }
}
