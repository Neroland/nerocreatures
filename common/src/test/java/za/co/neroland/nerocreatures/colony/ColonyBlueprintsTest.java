package za.co.neroland.nerocreatures.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The Menagerie NeroCreatures ships for NeroColonies under {@code data/nerocreatures/nerocolonies/blueprints/}:
 * three levels of a keeper's lodge with stalls (a Nest and a Feeding Trough each) where the colony's Beastkeepers
 * and Rancher work. It is data only (NeroCreatures never depends on NeroColonies), so this test checks the contract
 * NeroColonies applies when it loads it: only {@code nerocreatures:}, {@code nerolandcore:} and
 * {@code nerocolonies:} blocks (or air), only those namespaces as materials, at least one material, never a Starter
 * Works, {@code upgrade_to} only inside {@code nerocreatures}; plus what the generator promises: the Beastkeeper and
 * Rancher trades on every level, only the Nest and the Feeding Trough from this mod (no block that owns, holds or
 * moves a creature), every material a registered item, more stalls per level, and a lower level's stalls on the
 * same plot cells in the levels above. {@code tools/gen_colony_blueprints.py --check} is the fuller structural check
 * (reachability, light, floating blocks). The building morale file beside the blueprints names every level once with
 * a rising {@code bonus} of 1 to 10. In NeroColonies' namespace NeroCreatures ships only its livestock entries in
 * the {@code nerocolonies:penned} tag ({@link PennedLivestockTagTest}).
 */
class ColonyBlueprintsTest {

    private static final Set<String> ALLOWED = Set.of("nerocreatures", "nerolandcore", "nerocolonies");
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private static final List<String> LEVELS = List.of("menagerie_1", "menagerie_2", "menagerie_3");
    private static final List<String> TRADES = List.of("nerocolonies:beastkeeper", "nerocolonies:rancher");
    /** The only NeroCreatures blocks a colony builder may place: nothing owned, tracked or moved. */
    private static final Set<String> FITTINGS = Set.of("nerocreatures:nest", "nerocreatures:feeding_trough");
    /** The Neroland Core blocks the generator builds with. */
    private static final Set<String> CORE = Set.of("nerolandcore:nero_alloy_block", "nerolandcore:starsteel_block",
            "nerolandcore:plasma_glass_block", "nerolandcore:void_crystal_block");
    /** NeroColonies' MoraleBonusRules.MAX_BONUS. */
    private static final int MAX_MORALE_BONUS = 10;
    /** Fittings (nests plus troughs) per level. */
    private static final int[] COUNTS = {4, 12, 32};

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

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(new String(Files.readAllBytes(file), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    private static Map<String, JsonObject> blueprints() throws IOException {
        Path folder = resources().resolve("data/nerocreatures/nerocolonies/blueprints");
        Map<String, JsonObject> out = new TreeMap<>();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> list = Files.list(folder)) {
            list.filter(p -> p.toString().endsWith(".json")).forEach(files::add);
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            out.put(name.substring(0, name.length() - 5), read(file));
        }
        return out;
    }

    private static String blockId(String state) {
        int bracket = state.indexOf('[');
        String id = (bracket < 0 ? state : state.substring(0, bracket)).trim();
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    private static int width(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().get(0).getAsString().length();
    }

    private static int depth(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().size();
    }

    /** Every placed cell as "x,y,z" to its full state. */
    private static Map<String, String> grid(JsonObject blueprint) {
        JsonObject palette = blueprint.getAsJsonObject("palette");
        JsonArray layers = blueprint.getAsJsonArray("layers");
        Map<String, String> out = new HashMap<>();
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    String key = String.valueOf(row.charAt(x));
                    if (palette.has(key)) {
                        out.put(x + "," + y + "," + z, palette.get(key).getAsString());
                    }
                }
            }
        }
        return out;
    }

    /** Every fitted cell as "state@x,y,z" in plot cells: centred on X, flush with the plot's south edge. */
    private static Set<String> fittedCells(JsonObject blueprint, int plotWidth, int plotDepth) {
        int x0 = (plotWidth - width(blueprint)) / 2;
        int z0 = plotDepth - depth(blueprint);
        Set<String> out = new HashSet<>();
        for (Map.Entry<String, String> cell : grid(blueprint).entrySet()) {
            if (FITTINGS.contains(blockId(cell.getValue()))) {
                String[] c = cell.getKey().split(",");
                out.add(cell.getValue() + "@" + (Integer.parseInt(c[0]) + x0) + "," + c[1] + ","
                        + (Integer.parseInt(c[2]) + z0));
            }
        }
        return out;
    }

    private static int count(JsonObject blueprint, Set<String> blocks) {
        int n = 0;
        for (String state : grid(blueprint).values()) {
            if (blocks.contains(blockId(state))) {
                n++;
            }
        }
        return n;
    }

    @Test
    @DisplayName("three Menagerie levels, each keeping NeroColonies' mod-building rules, with Beastkeepers and a Rancher")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(new TreeSet<>(LEVELS), all.keySet());
        for (Map.Entry<String, JsonObject> entry : all.entrySet()) {
            String id = entry.getKey();
            JsonObject json = entry.getValue();
            assertFalse("founding".equals(json.get("stage").getAsString()), id + " is a Starter Works");
            assertEquals("farm", json.get("category").getAsString(), id + " category");
            JsonArray unlocks = json.getAsJsonArray("unlocks");
            List<String> trades = new ArrayList<>();
            for (JsonElement trade : unlocks) {
                trades.add(trade.getAsString());
            }
            assertEquals(TRADES, trades, id + " unlocks");
            for (Map.Entry<String, JsonElement> palette : json.getAsJsonObject("palette").entrySet()) {
                assertEquals(1, palette.getKey().length(), id + " palette key " + palette.getKey());
                String state = palette.getValue().getAsString();
                String block = blockId(state);
                assertTrue(AIR.contains(block) || ALLOWED.contains(namespace(block)), id + " places " + block);
                if (AIR.contains(block)) {
                    continue;
                }
                assertFalse(state.contains("["), id + " sets properties on " + block);
                if ("nerocreatures".equals(namespace(block))) {
                    assertTrue(FITTINGS.contains(block), id + " places " + block
                            + ": only the Nest and the Feeding Trough are safe for a colony builder");
                    assertTrue(Files.exists(resources().resolve("assets/nerocreatures/blockstates/" + path(block)
                            + ".json")), block + " has no blockstate");
                    assertTrue(Files.exists(resources().resolve("assets/nerocreatures/items/" + path(block)
                            + ".json")), block + " has no item");
                } else {
                    assertTrue(CORE.contains(block), id + " places " + block);
                }
            }
            JsonArray materials = json.getAsJsonArray("materials");
            assertTrue(materials != null && materials.size() > 0, id + " lists no materials");
            boolean own = false;
            for (JsonElement material : materials) {
                JsonObject m = material.getAsJsonObject();
                assertTrue(m.has("item") && !m.has("tag"), id + " material " + m);
                String item = m.get("item").getAsString();
                assertTrue(ALLOWED.contains(namespace(item)), id + " material " + m);
                if ("nerocreatures".equals(namespace(item))) {
                    own = true;
                    assertTrue(Files.exists(resources().resolve("assets/nerocreatures/items/" + path(item)
                            + ".json")), item);
                } else {
                    assertTrue(CORE.contains(item), id + " material " + item);
                }
                assertTrue(m.get("count").getAsInt() > 0, id + " material " + m);
            }
            assertTrue(own, id + " lists no NeroCreatures material");
            int level = LEVELS.indexOf(id) + 1;
            assertEquals(level, json.get("level").getAsInt(), id + " level");
            if (level < LEVELS.size()) {
                assertEquals("nerocreatures:" + LEVELS.get(level), json.get("upgrade_to").getAsString(), id);
            } else {
                assertFalse(json.has("upgrade_to"), id + " is the top level");
            }
        }
        Path data = resources().resolve("data/nerocreatures/nerocolonies");
        for (String folder : List.of("tending", "crops", "export_sales", "wonders")) {
            assertFalse(Files.exists(data.resolve(folder)), "the Menagerie ships no " + folder + " file");
        }
        List<String> colonyFiles = new ArrayList<>();
        Path colonyData = resources().resolve("data/nerocolonies");
        if (Files.isDirectory(colonyData)) {
            try (Stream<Path> walk = Files.walk(colonyData)) {
                walk.filter(Files::isRegularFile)
                        .forEach(p -> colonyFiles.add(colonyData.relativize(p).toString().replace('\\', '/')));
            }
        }
        assertEquals(List.of("tags/entity_type/penned.json"), colonyFiles,
                "in NeroColonies' namespace NeroCreatures ships only the nerocolonies:penned livestock entries");
    }

    @Test
    @DisplayName("the building morale file names every Menagerie level once, with a rising bonus of 1 to 10")
    void moraleFile() throws IOException {
        Path file = resources().resolve("data/nerocreatures/nerocolonies/morale/menagerie.json");
        assertTrue(Files.exists(file), "the Menagerie ships no building morale file");
        List<Path> present = new ArrayList<>();
        try (Stream<Path> list = Files.list(file.getParent())) {
            list.forEach(present::add);
        }
        assertEquals(List.of(file), present, "the morale folder holds only menagerie.json");
        JsonObject json = read(file);
        assertEquals(Set.of("buildings"), json.keySet(), "unknown fields in the building morale file");
        JsonArray buildings = json.getAsJsonArray("buildings");
        assertEquals(LEVELS.size(), buildings.size(), "one entry per level");
        int last = 0;
        for (int i = 0; i < buildings.size(); i++) {
            JsonObject entry = buildings.get(i).getAsJsonObject();
            assertEquals(Set.of("building", "bonus"), entry.keySet(), "entry " + i);
            assertEquals("nerocreatures:" + LEVELS.get(i), entry.get("building").getAsString(), "entry " + i);
            assertTrue(entry.get("bonus").getAsJsonPrimitive().isNumber(), "entry " + i + " bonus");
            int bonus = entry.get("bonus").getAsInt();
            assertEquals(entry.get("bonus").getAsDouble(), bonus, "entry " + i + " bonus is a whole number");
            assertTrue(bonus >= 1 && bonus <= MAX_MORALE_BONUS, "entry " + i + " bonus must be 1 to "
                    + MAX_MORALE_BONUS);
            assertTrue(bonus > last, LEVELS.get(i) + "'s bonus does not rise");
            last = bonus;
        }
    }

    @Test
    @DisplayName("every level has a full floor, a south door, fits NeroColonies' default limits, never shrinks and has a name")
    void shapeAndNames() throws IOException {
        JsonObject lang = read(resources().resolve("assets/nerocreatures/lang/en_us.json"));
        Map<String, JsonObject> all = blueprints();
        int width = 0;
        int depth = 0;
        int bill = 0;
        for (String id : LEVELS) {
            JsonObject json = all.get(id);
            assertNotNull(json, id);
            String name = json.get("name").getAsString();
            assertEquals("blueprint.nerocreatures." + id, name);
            assertTrue(lang.has(name), "en_us has no " + name);
            JsonObject palette = json.getAsJsonObject("palette");
            JsonArray layers = json.getAsJsonArray("layers");
            assertTrue(layers.size() <= 40, id + " is " + layers.size() + " high");
            JsonArray floor = layers.get(0).getAsJsonArray();
            assertTrue(floor.size() <= 32, id + " is " + floor.size() + " deep");
            for (JsonElement row : floor) {
                String cells = row.getAsString();
                assertTrue(cells.length() <= 32, id + " is " + cells.length() + " wide");
                for (char c : cells.toCharArray()) {
                    String key = String.valueOf(c);
                    assertTrue(palette.has(key) && !AIR.contains(blockId(palette.get(key).getAsString())),
                            id + " has a hole in its floor");
                }
            }
            JsonArray front = layers.get(1).getAsJsonArray();
            String southRow = front.get(front.size() - 1).getAsString();
            boolean open = false;
            for (char c : southRow.toCharArray()) {
                String key = String.valueOf(c);
                open |= palette.has(key) && AIR.contains(blockId(palette.get(key).getAsString()));
            }
            assertTrue(open, id + " has no south entrance");
            assertTrue(width(json) >= width && depth(json) >= depth, id + " shrinks");
            width = width(json);
            depth = depth(json);
            int total = 0;
            for (JsonElement material : json.getAsJsonArray("materials")) {
                total += material.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(total > bill, id + "'s bill does not rise");
            bill = total;
        }
    }

    @Test
    @DisplayName("each level adds stalls and keeps the ones below in place")
    void stallsGrowAndStay() throws IOException {
        Map<String, JsonObject> all = blueprints();
        JsonObject top = all.get(LEVELS.get(LEVELS.size() - 1));
        int plotWidth = width(top);
        int plotDepth = depth(top);
        for (int i = 0; i < LEVELS.size(); i++) {
            JsonObject level = all.get(LEVELS.get(i));
            String id = LEVELS.get(i);
            assertEquals(COUNTS[i], count(level, FITTINGS), id + " fittings");
            assertEquals(count(level, Set.of("nerocreatures:nest")),
                    count(level, Set.of("nerocreatures:feeding_trough")), id + ": one trough per nest");
            for (int j = i + 1; j < LEVELS.size(); j++) {
                Set<String> lower = fittedCells(level, plotWidth, plotDepth);
                Set<String> upper = fittedCells(all.get(LEVELS.get(j)), plotWidth, plotDepth);
                assertTrue(upper.containsAll(lower), id + "'s stalls move in " + LEVELS.get(j));
            }
        }
    }
}
