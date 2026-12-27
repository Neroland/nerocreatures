package za.co.neroland.nerocreatures.conservatory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;

/**
 * Which two ordinary species can lay which rare egg in a good conservatory. Data, read once from
 * {@link #RESOURCE} in the jar; an unreadable file means no pairs, never a crash.
 */
public record RarePairs(int schema, List<Pair> pairs) {

    public static final String RESOURCE = "/data/nerocreatures/creature_data/rare_pairs.json";

    /** Two parents (entity id paths, in either order) and the rare species of their egg. */
    public record Pair(String first, String second, String rare) {

        public static final Codec<Pair> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("first").forGetter(Pair::first),
                Codec.STRING.fieldOf("second").forGetter(Pair::second),
                Codec.STRING.fieldOf("rare").forGetter(Pair::rare)
        ).apply(instance, Pair::new));

        public boolean matches(String a, String b) {
            return this.first.equals(a) && this.second.equals(b) || this.first.equals(b) && this.second.equals(a);
        }
    }

    public static final Codec<RarePairs> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("schema", 1).forGetter(RarePairs::schema),
            Pair.CODEC.listOf().optionalFieldOf("pairs", List.of()).forGetter(RarePairs::pairs)
    ).apply(instance, RarePairs::new));

    private static volatile RarePairs loaded;

    public RarePairs {
        pairs = List.copyOf(pairs);
    }

    public static RarePairs get() {
        RarePairs table = loaded;
        if (table == null) {
            table = load();
            loaded = table;
        }
        return table;
    }

    /** The rare species {@code a} and {@code b} can lay together, if any. */
    public Optional<String> rareOf(String a, String b) {
        for (Pair pair : this.pairs) {
            if (pair.matches(a, b)) {
                return Optional.of(pair.rare());
            }
        }
        return Optional.empty();
    }

    /** Whether this species only ever comes from a rare egg. */
    public boolean isRare(String species) {
        for (Pair pair : this.pairs) {
            if (pair.rare().equals(species)) {
                return true;
            }
        }
        return false;
    }

    private static RarePairs load() {
        try (InputStream in = RarePairs.class.getResourceAsStream(RESOURCE)) {
            if (in != null) {
                try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    Optional<RarePairs> read = CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).result();
                    if (read.isPresent()) {
                        return read.get();
                    }
                }
            }
        } catch (java.io.IOException | RuntimeException e) {
            NeroCreaturesCommon.LOGGER.error("[NeroCreatures] The rare pair table could not be read: {}",
                    e.getClass().getSimpleName());
            return new RarePairs(1, List.of());
        }
        NeroCreaturesCommon.LOGGER.error("[NeroCreatures] The rare pair table is missing or malformed.");
        return new RarePairs(1, List.of());
    }
}
