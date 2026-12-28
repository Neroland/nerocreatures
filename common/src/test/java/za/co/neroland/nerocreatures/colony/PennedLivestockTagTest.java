package za.co.neroland.nerocreatures.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerocreatures.entity.tame.LivestockCreature;

/**
 * NeroCreatures' entries in NeroColonies' {@code nerocolonies:penned} entity type tag
 * ({@code data/nerocolonies/tags/entity_type/penned.json}): the four livestock species and nothing else. They are
 * the untameable, breedable {@link LivestockCreature} species, so a colony pen herds, breeds and culls them without
 * ever taming or owning one; pets, mounts, hostiles and bosses never appear. The file adds to the tag
 * ({@code "replace": false}) and never replaces NeroColonies' own farm animals. Every species has a breeding food tag,
 * which is what the pen feeds from colony storage.
 */
class PennedLivestockTagTest {

    /** Entity id to its class. Each must be a {@link LivestockCreature}. */
    private static final Map<String, String> LIVESTOCK = new TreeMap<>(Map.of(
            "nerocreatures:lode_tortoise", "za.co.neroland.nerocreatures.entity.luna.LodeTortoise",
            "nerocreatures:mossback", "za.co.neroland.nerocreatures.entity.greenxertz.Mossback",
            "nerocreatures:nimbus_calf", "za.co.neroland.nerocreatures.entity.rare.NimbusCalf",
            "nerocreatures:opal_strutter", "za.co.neroland.nerocreatures.entity.rare.OpalStrutter",
            "nerocreatures:prism_stag", "za.co.neroland.nerocreatures.entity.nyxara.PrismStag",
            "nerocreatures:rime_yak", "za.co.neroland.nerocreatures.entity.glacira.RimeYak"));

    private static Path resources() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            Path candidate = p.resolve("common/src/main/resources");
            if (Files.isDirectory(candidate.resolve("data/nerocreatures"))) {
                return candidate;
            }
        }
        throw new IllegalStateException("resources not found above " + dir);
    }

    @Test
    @DisplayName("the penned tag adds exactly the four livestock species, each untameable livestock with a breeding food")
    void pennedTag() throws IOException, ClassNotFoundException {
        Path file = resources().resolve("data/nerocolonies/tags/entity_type/penned.json");
        assertTrue(Files.isRegularFile(file), "missing nerocolonies:penned entries");
        JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        assertTrue(json.has("replace") && !json.get("replace").getAsBoolean(),
                "the file adds to NeroColonies' tag and never replaces it");
        TreeSet<String> values = new TreeSet<>();
        for (JsonElement value : json.getAsJsonArray("values")) {
            assertTrue(values.add(value.getAsString()), "listed twice: " + value);
        }
        assertEquals(LIVESTOCK.keySet(), values);
        ClassLoader loader = PennedLivestockTagTest.class.getClassLoader();
        for (Map.Entry<String, String> entry : LIVESTOCK.entrySet()) {
            Class<?> type = Class.forName(entry.getValue(), false, loader);
            assertTrue(LivestockCreature.class.isAssignableFrom(type), entry.getKey() + " is livestock");
            String species = entry.getKey().substring("nerocreatures:".length());
            assertTrue(Files.isRegularFile(resources().resolve("data/nerocreatures/tags/item/food/" + species + ".json")),
                    entry.getKey() + " has a breeding food tag");
        }
        assertFalse(values.stream().anyMatch(id -> !id.startsWith("nerocreatures:")), "only NeroCreatures' own ids");
    }
}
