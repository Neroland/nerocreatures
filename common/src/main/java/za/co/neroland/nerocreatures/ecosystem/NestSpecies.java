package za.co.neroland.nerocreatures.ecosystem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.block.EggData;
import za.co.neroland.nerocreatures.block.EggLaying;
import za.co.neroland.nerocreatures.block.WildNestLook;
import za.co.neroland.nerocreatures.trait.Inheritance;
import za.co.neroland.nerocreatures.trait.TraitPool;

/**
 * The creatures that build wild nests. One line each; a new nesting creature is a new line here and a
 * row in {@code wiki/Living-Ecosystems.md}.
 *
 * @param id     registry path of the creature
 * @param look   what the nest is made of
 * @param side   the side of the wild balance the nest belongs to
 * @param fights whether residents defend the ground round the nest; the gentle ones do not
 * @param drop   what a nest holds when the creature has no egg item of its own
 */
public record NestSpecies(String id, WildNestLook look, BalanceRules.Side side, boolean fights, String drop) {

    private static final Map<String, NestSpecies> TABLE = new LinkedHashMap<>();
    /** Gentle flyers whose young need no ground under them: the ones that nest on a tree. */
    private static final Set<String> IN_TREES = Set.of("lumen_moth", "spore_drifter");

    static {
        // Luna and the other moons
        add("lunar_stalker", WildNestLook.BURROW, BalanceRules.Side.PREDATORS, true, "stalker_sinew");
        add("lumen_moth", WildNestLook.MOSS, BalanceRules.Side.GRAZERS, false, "lumen_dust");
        add("lode_tortoise", WildNestLook.BURROW, BalanceRules.Side.GRAZERS, false, "lode_scute");
        // Mars
        add("strata_hound", WildNestLook.BURROW, BalanceRules.Side.PREDATORS, true, "charged_sand");
        // Cindara
        add("slag_beetle", WildNestLook.EMBER, BalanceRules.Side.GRAZERS, true, "slag_carapace");
        add("magma_wader", WildNestLook.EMBER, BalanceRules.Side.PREDATORS, true, "heat_gland");
        // Glacira
        add("frost_lurker", WildNestLook.ICE, BalanceRules.Side.PREDATORS, true, "cryo_fang");
        add("glacite_wisp", WildNestLook.ICE, BalanceRules.Side.GRAZERS, false, "void_essence");
        // Greenxertz
        add("spore_drifter", WildNestLook.MOSS, BalanceRules.Side.GRAZERS, false, "drifter_spores");
        // Nyxara and other crystal country
        add("shardback", WildNestLook.CRYSTAL, BalanceRules.Side.PREDATORS, true, "mirror_scale");
        add("xertz_forager", WildNestLook.CRYSTAL, BalanceRules.Side.GRAZERS, false, "refined_crystal");
        // Asteroids
        add("magnet_crab", WildNestLook.CRYSTAL, BalanceRules.Side.GRAZERS, true, "graviton_node");
    }

    private static void add(String id, WildNestLook look, BalanceRules.Side side, boolean fights, String drop) {
        TABLE.put(id, new NestSpecies(id, look, side, fights, drop));
    }

    /** Every nesting creature, in table order. */
    public static List<NestSpecies> all() {
        return List.copyOf(TABLE.values());
    }

    /** The line for a creature's registry path, or null when it builds no nest. */
    @Nullable
    public static NestSpecies of(String id) {
        return TABLE.get(id);
    }

    /** Whether this creature also nests on the bough of a living tree. */
    public boolean inTrees() {
        return IN_TREES.contains(this.id);
    }

    public Identifier key() {
        return Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, this.id);
    }

    /** The creature itself, or null should it not be registered. */
    @Nullable
    public EntityType<?> type() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(this.key()).orElse(null);
    }

    /** One thing out of the nest: the creature's own egg with traits of its own, else its drop. */
    public ItemStack egg(RandomSource random) {
        Item egg = item(EggLaying.eggPath(this.id));
        if (egg == null) {
            Item other = item(this.drop);
            return other == null ? ItemStack.EMPTY : new ItemStack(other);
        }
        ItemStack stack = new ItemStack(egg);
        new EggData(this.key().toString(), Inheritance.fresh(TraitPool.get(), random)).write(stack);
        return stack;
    }

    @Nullable
    private static Item item(String path) {
        return BuiltInRegistries.ITEM
                .getOptional(Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, path)).orElse(null);
    }
}
