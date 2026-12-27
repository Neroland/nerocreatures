package za.co.neroland.nerocreatures.conservatory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.block.EggLaying;
import za.co.neroland.nerocreatures.entity.rare.RareRules;

class RareSpeciesTest {

    private static final List<String> RARE = List.of("glimmer_hare", "opal_strutter", "nimbus_calf");

    @Test
    void everyRareSpeciesHasExactlyOnePairOfOrdinaryParents() {
        Set<String> made = new HashSet<>();
        for (RarePairs.Pair pair : RarePairs.get().pairs()) {
            assertTrue(made.add(pair.rare()), pair.rare());
            assertFalse(RARE.contains(pair.first()) || RARE.contains(pair.second()), "a rare parent");
            assertFalse(pair.first().equals(pair.second()));
        }
        assertEquals(Set.copyOf(RARE), made);
        for (String species : RARE) {
            assertTrue(RarePairs.get().isRare(species));
        }
        assertFalse(RarePairs.get().isRare("rime_yak"));
    }

    @Test
    void theRareEggTagListsEveryRareEgg() throws IOException {
        List<String> listed = new ArrayList<>();
        for (JsonElement value : json("/data/nerocreatures/tags/item/rare_eggs.json").getAsJsonArray("values")) {
            listed.add(value.getAsString());
        }
        assertEquals(RARE.stream().map(id -> "nerocreatures:" + EggLaying.eggPath(id)).toList(), listed);
    }

    @Test
    void everyRareSpeciesHasItsFilesAndTexts() throws IOException {
        JsonObject lang = json("/assets/nerocreatures/lang/en_us.json");
        for (String id : RARE) {
            // Data folders have their plural names below Minecraft 1.21.
            //? if >=1.21 {
            String loot = "loot_table/entities/";
            String food = "tags/item/food/";
            //?} else {
            /*String loot = "loot_tables/entities/";
            String food = "tags/items/food/";
            *///?}
            for (String path : List.of(loot + id, food + id,
                    "neroland_gates/bestiary/scanned/" + id, "neroland_gates/bestiary/studied/" + id)) {
                assertNotNull(json("/data/nerocreatures/" + path + ".json"), path);
            }
            assertTrue(lang.has("entity.nerocreatures." + id), id);
            assertTrue(lang.has("item.nerocreatures." + id + "_egg"), id);
        }
        for (ConservatoryState state : ConservatoryState.values()) {
            assertTrue(lang.has("screen.nerocreatures.conservatory.state." + state.key()), state.key());
            assertTrue(state == ConservatoryState.WORKING
                    || lang.has("screen.nerocreatures.conservatory.help." + state.key()), state.key());
        }
        for (ComfortRules.Part part : ComfortRules.Part.values()) {
            assertTrue(lang.has("screen.nerocreatures.conservatory.part." + part.key()), part.key());
            assertTrue(lang.has("screen.nerocreatures.conservatory.hint." + part.key()), part.key());
        }
    }

    @Test
    void productsAreTimedAndCapped() {
        assertEquals(8000, RareRules.productTicks(0, 8000));
        assertEquals(RareRules.MIN_PRODUCT_TICKS, RareRules.productTicks(5, 8000));
        assertEquals(9000, RareRules.productTicks(9000, 8000));
        assertEquals(1, RareRules.yield(1, 1));
        assertEquals(2, RareRules.yield(1, 2));
        assertEquals(RareRules.PRODUCT_CAP, RareRules.yield(3, 9));
    }

    @Test
    void aHarePointsOnlyAtNestsWorthPointingAt() {
        assertFalse(RareRules.pointsAt(4.0D, 96));
        assertTrue(RareRules.pointsAt(400.0D, 96));
        assertFalse(RareRules.pointsAt(97.0D * 97.0D, 96));
    }

    @Test
    void aCalfBobsOnlyWhileIdleAndFree() {
        assertTrue(RareRules.bobs(true, true, false, 0));
        assertFalse(RareRules.bobs(true, true, false, 1));
        assertFalse(RareRules.bobs(false, true, false, 0));
        assertFalse(RareRules.bobs(true, false, false, 0));
        assertFalse(RareRules.bobs(true, true, true, 0));
    }

    private static JsonObject json(String path) throws IOException {
        try (InputStream in = RareSpeciesTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
