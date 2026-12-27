package za.co.neroland.nerocreatures.ecosystem;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.spawn.HabitatTags;

/**
 * The creatures that migrate, and the country they do it in. One line each; a new migrating creature is a new
 * line here and a row in {@code wiki/Living-Ecosystems.md}.
 */
public record HerdSpecies(String id, TagKey<Biome> country) {

    public static final List<HerdSpecies> ALL = List.of(
            new HerdSpecies("lode_tortoise", HabitatTags.LUNA),
            new HerdSpecies("dune_loper", HabitatTags.MARS),
            new HerdSpecies("rime_yak", HabitatTags.GLACIRA),
            new HerdSpecies("mossback", HabitatTags.GREENXERTZ),
            new HerdSpecies("prism_stag", HabitatTags.NYXARA));

    @Nullable
    public static HerdSpecies of(String id) {
        for (HerdSpecies species : ALL) {
            if (species.id().equals(id)) {
                return species;
            }
        }
        return null;
    }

    /** The migrating creature of this biome, or null. */
    @Nullable
    static HerdSpecies in(Holder<Biome> biome) {
        for (HerdSpecies species : ALL) {
            if (biome.is(species.country())) {
                return species;
            }
        }
        return null;
    }

    @Nullable
    public EntityType<?> type() {
        return BuiltInRegistries.ENTITY_TYPE
                .getOptional(Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, this.id)).orElse(null);
    }
}
