package za.co.neroland.nerocreatures.ecosystem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;

import za.co.neroland.nerocreatures.block.WildNestLook;
import za.co.neroland.nerocreatures.ecosystem.BalanceRules.Levels;
import za.co.neroland.nerocreatures.ecosystem.BalanceRules.Side;

/** The saved side of the wild balance, without a world. */
class WildBalanceTest {

    private static final double PER_DAY = 8.0D;

    @Test
    void ordinaryCountryHasNoRow() {
        WildBalance data = new WildBalance();
        assertEquals(BalanceRules.Levels.NORMAL, data.levels(new BlockPos(10, 60, 10), 5L, PER_DAY));
        assertEquals(0, data.regionCount());
    }

    @Test
    void aDeathCountsInItsRegionAndHealsWithTheDays() {
        WildBalance data = new WildBalance();
        BlockPos here = new BlockPos(10, 60, 10);
        data.lower(here, Side.GRAZERS, 20.0D, 3L, PER_DAY);
        assertEquals(30.0D, data.levels(here, 3L, PER_DAY).grazers());
        assertEquals(38.0D, data.levels(here, 4L, PER_DAY).grazers());
        assertEquals(50.0D, data.levels(here, 40L, PER_DAY).grazers());
        assertEquals(50.0D, data.levels(new BlockPos(200, 60, 10), 3L, PER_DAY).grazers());
    }

    @Test
    void theStoreNeverOutgrowsItsCap() {
        WildBalance data = new WildBalance();
        for (int i = 0; i < BalanceRules.MAX_REGIONS + 300; i++) {
            data.lower(new BlockPos(i * 128, 60, 0), Side.PREDATORS, 30.0D, 1L, PER_DAY);
        }
        assertEquals(BalanceRules.MAX_REGIONS, data.regionCount());
        // The newest stayed, the longest untouched went.
        assertEquals(20.0D, data.levels(new BlockPos((BalanceRules.MAX_REGIONS + 299) * 128, 60, 0), 1L, PER_DAY)
                .predators());
        assertEquals(50.0D, data.levels(BlockPos.ZERO, 1L, PER_DAY).predators());
        // Much later everything is ordinary again and makes room at once.
        data.lower(new BlockPos(-5000, 60, 0), Side.GRAZERS, 10.0D, 90L, PER_DAY);
        assertEquals(1, data.regionCount());
    }

    @Test
    void theNearestNestIsFoundOnTheMap() {
        WildBalance data = new WildBalance();
        BlockPos near = new BlockPos(40, 10, 0);
        BlockPos far = new BlockPos(0, 100, 90);
        assertTrue(data.addNest(far, "lumen_moth"));
        assertTrue(data.addNest(near, "slag_beetle"));
        assertEquals(near, data.nearestNest(new BlockPos(0, 100, 0), 96).pos());
        assertEquals(null, data.nearestNest(new BlockPos(0, 100, 0), 39));
        data.removeNest(near);
        assertEquals(far, data.nearestNest(new BlockPos(0, 100, 0), 96).pos());
    }

    @Test
    void aGroveLiftsItsOwnRegionOnly() {
        WildBalance data = new WildBalance();
        BlockPos grove = new BlockPos(20, 70, 20);
        data.groveDay(grove, 0.0D, 3L, PER_DAY);
        assertEquals(0, data.regionCount());
        data.groveDay(grove, 1.0D, 3L, PER_DAY);
        assertEquals(62.0D, data.levels(grove, 3L, PER_DAY).grazers());
        assertEquals(62.0D, data.levels(grove, 3L, PER_DAY).predators());
        assertEquals(Levels.NORMAL, data.levels(new BlockPos(500, 70, 20), 3L, PER_DAY));
        assertEquals(1, data.regionCount());
    }

    @Test
    void theNestIndexIsCapped() {
        WildBalance data = new WildBalance();
        int added = 0;
        for (int i = 0; i < 1000; i++) {
            if (data.addNest(new BlockPos(i * 100, 60, 0), "lumen_moth")) {
                added++;
            }
        }
        assertEquals(added, data.nests().size());
        assertTrue(added < 1000);
        assertFalse(data.hasRoomForNest());
    }

    @Test
    void savedAndLoadedIsTheSameAndNamesNobody() {
        WildBalance data = new WildBalance();
        BlockPos here = new BlockPos(-300, 60, 700);
        data.lower(here, Side.PREDATORS, 11.0D, 7L, PER_DAY);
        data.addNest(here, "frost_lurker");
        Codec<WildBalance> codec = WildBalance.codec();
        JsonElement saved = codec.encodeStart(JsonOps.INSTANCE, data).result().orElseThrow();
        WildBalance loaded = codec.parse(JsonOps.INSTANCE, saved).result().orElseThrow();
        assertEquals(39.0D, loaded.levels(here, 7L, PER_DAY).predators());
        assertEquals("frost_lurker", loaded.nearestNest(here, 5).species());
        assertEquals(Set.of("regions", "nests"), saved.getAsJsonObject().keySet());
        assertEquals(Set.of("x", "z", "grazers", "predators", "day"),
                saved.getAsJsonObject().getAsJsonArray("regions").get(0).getAsJsonObject().keySet());
        assertEquals(Set.of("pos", "species"),
                saved.getAsJsonObject().getAsJsonArray("nests").get(0).getAsJsonObject().keySet());
    }

    @Test
    void theNestTableUsesEveryLookAndBothSides() {
        Set<WildNestLook> looks = new HashSet<>();
        Set<Side> sides = new HashSet<>();
        for (NestSpecies species : NestSpecies.all()) {
            looks.add(species.look());
            sides.add(species.side());
            assertEquals(species, NestSpecies.of(species.id()));
            if (species.side() == Side.PREDATORS) {
                assertTrue(species.fights(), species.id());
            }
        }
        assertEquals(Set.copyOf(Arrays.asList(WildNestLook.values())), looks);
        assertEquals(2, sides.size());
    }

    @Test
    void onlyGentleCreaturesNestInTrees() {
        List<NestSpecies> inTrees = NestSpecies.all().stream().filter(NestSpecies::inTrees).toList();
        assertEquals(List.of("lumen_moth", "spore_drifter"), inTrees.stream().map(NestSpecies::id).toList());
        for (NestSpecies species : inTrees) {
            assertFalse(species.fights(), species.id());
        }
    }
}
