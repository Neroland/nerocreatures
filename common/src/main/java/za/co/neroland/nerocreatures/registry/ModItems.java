package za.co.neroland.nerocreatures.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ItemLike;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.item.CaptainsLedgerItem;
import za.co.neroland.nerocreatures.item.CapturePodItem;
import za.co.neroland.nerocreatures.item.DrifterSporesItem;
import za.co.neroland.nerocreatures.item.DroneShellItem;
import za.co.neroland.nerocreatures.item.FieldScannerItem;
import za.co.neroland.nerocreatures.item.SigilItem;
import za.co.neroland.nerocreatures.item.StaticJarItem;
import za.co.neroland.nerocreatures.item.gear.CreatureGearItem;
import za.co.neroland.nerocreatures.item.HuntHornItem;
import za.co.neroland.nerocreatures.item.gear.GearKind;

/**
 * NeroCreatures' item registrations — the creature drops.
 *
 * <p>Registration rides on <b>Neroland Core's</b> {@code RegistrationProvider} seam rather than a
 * NeroCreatures-specific one: the seam takes the mod id as a parameter, is published API on Core
 * (which every Nero mod already hard-depends on and which loads first), and ships one ServiceLoader
 * impl per loader inside Core's own jars — so there is nothing to duplicate here.
 *
 * <p>On Fabric that impl registers <em>eagerly</em>, at the moment this class is initialised, which
 * is why {@link #init()} exists. On NeoForge and Forge it creates a {@code DeferredRegister} that is
 * attached to the mod event bus by the {@code RegistrationProvider.attach(...)} call in each of
 * those loaders' entry points.
 *
 * <p>Every drop here is a <b>material</b>, not a tool: it exists to be consumed by another mod's
 * recipes. The canonical mapping of creature &rarr; drop &rarr; tag &rarr; consuming mod lives in
 * {@code wiki/Drop-Map.md}; keep the two in sync.
 */
public final class ModItems {

    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroCreaturesCommon.MOD_ID);

    /** Void Crawler drop — condensed darkness; exotic/quantum recipe input. */
    public static final RegistryEntry<Item> VOID_ESSENCE = ITEMS.register("void_essence",
            key -> new Item(new Item.Properties().setId(key)));

    /** Lunar Stalker drop — tough hide; armour and insulation input. */
    public static final RegistryEntry<Item> STALKER_HIDE = ITEMS.register("stalker_hide",
            key -> new Item(new Item.Properties().setId(key)));

    /** Lunar Stalker drop — elastic sinew; taming reagent and cabling input. */
    public static final RegistryEntry<Item> STALKER_SINEW = ITEMS.register("stalker_sinew",
            key -> new Item(new Item.Properties().setId(key)));

    /** Crystal Golem drop — a lattice-perfect gem; optics and lens input ({@code c:gems}). */
    public static final RegistryEntry<Item> REFINED_CRYSTAL = ITEMS.register("refined_crystal",
            key -> new Item(new Item.Properties().setId(key)));

    /** Asteroid Worm drop — armour plating; heavy machine casing input. */
    public static final RegistryEntry<Item> WORM_CHITIN = ITEMS.register("worm_chitin",
            key -> new Item(new Item.Properties().setId(key)));

    /** Asteroid Worm drop — swallowed rock, half-digested; ore-processing input ({@code c:dusts}). */
    public static final RegistryEntry<Item> ORE_SLURRY = ITEMS.register("ore_slurry",
            key -> new Item(new Item.Properties().setId(key)));

    /** Plasma Slime drop — a still-charged cell; energy and taming input. */
    public static final RegistryEntry<Item> PLASMA_CELL = ITEMS.register("plasma_cell",
            key -> new Item(new Item.Properties().setId(key)));

    /** Space Pirate drop — stolen goods; trade/economy value rather than a recipe input. */
    public static final RegistryEntry<Item> CONTRABAND = ITEMS.register("contraband",
            key -> new Item(new Item.Properties().setId(key)));

    /** Rogue Android drop — recovered boards; electronics input. */
    public static final RegistryEntry<Item> SALVAGED_CIRCUITRY = ITEMS.register("salvaged_circuitry",
            key -> new Item(new Item.Properties().setId(key)));

    /** Heavy Rogue Android drop — an intact processing core; rare automation input. */
    public static final RegistryEntry<Item> ANDROID_CORE = ITEMS.register("android_core",
            key -> new Item(new Item.Properties().stacksTo(16).setId(key)));

    // --- 0.5.0 habitat drops ----------------------------------------------------

    /** Lumen Moth drop — luminous wing-scale dust; light source input ({@code c:dusts/lumen}). */
    public static final RegistryEntry<Item> LUMEN_DUST = ITEMS.register("lumen_dust",
            key -> new Item(new Item.Properties().setId(key)));

    /** Echo Shrike drop — the ear membrane; resonates with sound. Acoustic and instrument input. */
    public static final RegistryEntry<Item> RESONANT_MEMBRANE = ITEMS.register("resonant_membrane",
            key -> new Item(new Item.Properties().setId(key)));

    /** Lode Tortoise drop — a mineral-laced shell plate; machine and suit plating input. */
    public static final RegistryEntry<Item> LODE_SCUTE = ITEMS.register("lode_scute",
            key -> new Item(new Item.Properties().setId(key)));

    /** Dust Devil drop — static-charged red sand; sensor and energy reagent ({@code c:dusts/charged_sand}). */
    public static final RegistryEntry<Item> CHARGED_SAND = ITEMS.register("charged_sand",
            key -> new Item(new Item.Properties().setId(key)));

    /** Slag Beetle drop — a heat-proof carapace plate; shield facing and furnace lining input. */
    public static final RegistryEntry<Item> SLAG_CARAPACE = ITEMS.register("slag_carapace",
            key -> new Item(new Item.Properties().setId(key)));

    /** Magma Wader drop — a thermal organ; heat-exchanger and lava-walking gear reagent. */
    public static final RegistryEntry<Item> HEAT_GLAND = ITEMS.register("heat_gland",
            key -> new Item(new Item.Properties().setId(key)));

    /** Rime Yak product (shearing) — insulating wool; cold-world suit and cryo-line lagging input. */
    public static final RegistryEntry<Item> RIME_WOOL = ITEMS.register("rime_wool",
            key -> new Item(new Item.Properties().setId(key)));

    /**
     * Rime Yak product (a bucket on an adult) — a cooling reagent; machine coolant input. The bucket
     * comes back when it is used in a crafting recipe.
     */
    public static final RegistryEntry<Item> COOLANT_MILK = ITEMS.register("coolant_milk",
            key -> new Item(new Item.Properties().stacksTo(16).craftRemainder(Items.BUCKET).setId(key)));

    /** Frost Lurker drop — a cryogenic fang; freezer and cryo-storage reagent. */
    public static final RegistryEntry<Item> CRYO_FANG = ITEMS.register("cryo_fang",
            key -> new Item(new Item.Properties().setId(key)));

    /** Spore Drifter product — a bottle of spores: two bone-meal growths, the bottle comes back. */
    public static final RegistryEntry<Item> DRIFTER_SPORES = ITEMS.register("drifter_spores",
            key -> new DrifterSporesItem(new Item.Properties().stacksTo(16).setId(key)));

    /** Bloom Host drop — the flower's living core; organic regen catalyst. */
    public static final RegistryEntry<Item> BLOOM_HEART = ITEMS.register("bloom_heart",
            key -> new Item(new Item.Properties().setId(key)));

    /** Mossback drop — a leather-class hide ({@code c:leathers}). */
    public static final RegistryEntry<Item> MOSSBACK_HIDE = ITEMS.register("mossback_hide",
            key -> new Item(new Item.Properties().setId(key)));

    /** Mossback drop — livestock meat, raw ({@code c:foods/raw_meat}). */
    public static final RegistryEntry<Item> RAW_MOSSBACK = ITEMS.register("raw_mossback",
            key -> new Item(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()).setId(key)));

    /** Cooked Mossback ({@code c:foods/cooked_meat}). */
    public static final RegistryEntry<Item> COOKED_MOSSBACK = ITEMS.register("cooked_mossback",
            key -> new Item(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build()).setId(key)));

    /** Drift Leviathan product (shearing) — a rare renewable barnacle; hull sealant / organic polymer. */
    public static final RegistryEntry<Item> LEVIATHAN_BARNACLE = ITEMS.register("leviathan_barnacle",
            key -> new Item(new Item.Properties().setId(key)));

    /** Prism Stag product (shed antlers) — renewable optical crystal; cuts into Refined Crystal. */
    public static final RegistryEntry<Item> PRISM_ANTLER = ITEMS.register("prism_antler",
            key -> new Item(new Item.Properties().setId(key)));

    /** Shardback drop — a reflective scale; reflector plating input. */
    public static final RegistryEntry<Item> MIRROR_SCALE = ITEMS.register("mirror_scale",
            key -> new Item(new Item.Properties().setId(key)));

    /** Gravity Leech drop — a gravity reagent; Graviton Boots and anti-grav parts elsewhere. */
    public static final RegistryEntry<Item> GRAVITON_NODE = ITEMS.register("graviton_node",
            key -> new Item(new Item.Properties().setId(key)));

    /**
     * Pirate Captain's log: marks one pirate stash for the captain's killer ({@code item/CaptainsLedgerItem}).
     * Given straight to the credited killer, never dropped on the ground.
     */
    public static final RegistryEntry<Item> CAPTAINS_LEDGER = ITEMS.register("captains_ledger",
            key -> new CaptainsLedgerItem(new Item.Properties().stacksTo(1).setId(key)));

    /**
     * Static Swarm, bottled (a glass bottle on a weakened swarm): thrown, it briefly disables
     * mechanical creatures ({@code entity/wrecks/StaticJarBurst}). Tagged as a tool.
     */
    public static final RegistryEntry<Item> STATIC_JAR = ITEMS.register("static_jar",
            key -> new StaticJarItem(new Item.Properties().stacksTo(16).setId(key)));

    /**
     * The Field Scanner: hold Use on a creature to scan it into the Bestiary; Sneak +
     * Use opens the Bestiary. Stack size 1, no durability.
     */
    public static final RegistryEntry<Item> FIELD_SCANNER = ITEMS.register("field_scanner",
            key -> new FieldScannerItem(new Item.Properties().stacksTo(1).setId(key)));

    /**
     * Planet-boss drop — the proof you killed one, and the ecosystem's top-tier reagent.
     *
     * <p>It stacks to 8 rather than 64 because it is meant to be counted rather than accumulated: a
     * trophy is one boss. Every planet boss drops this same item — the trophy is the <b>tier</b>, not
     * the creature — so a downstream recipe can ask for "a boss kill" without caring which world it
     * happened on.
     */
    public static final RegistryEntry<Item> APEX_TROPHY = ITEMS.register("apex_trophy",
            key -> new Item(new Item.Properties().stacksTo(8).setId(key)));

    // --- 0.5.0 boss signature drops (one per boss, beside the shared trophy) -------

    /** Rime Matriarch drop — a cryogenic core; crafts Rime Flasks, coolant/reactor cooling elsewhere. */
    public static final RegistryEntry<Item> MATRIARCH_FROSTCORE = ITEMS.register("matriarch_frostcore",
            key -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).setId(key)));

    /** Bloom Sovereign drop — breaks down into four Bloom Hearts; a growth catalyst elsewhere. */
    public static final RegistryEntry<Item> SOVEREIGN_SEED = ITEMS.register("sovereign_seed",
            key -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).setId(key)));

    /** Facet Colossus drop — an optical focus plate (lasers, resonators). */
    public static final RegistryEntry<Item> COLOSSUS_FACET = ITEMS.register("colossus_facet",
            key -> new Item(new Item.Properties().rarity(Rarity.RARE).setId(key)));

    /** Cinder Tyrant drop — a still-burning ember; high-heat fuel or catalyst. */
    public static final RegistryEntry<Item> TYRANT_EMBER = ITEMS.register("tyrant_ember",
            key -> new Item(new Item.Properties().rarity(Rarity.RARE).setId(key)));

    // --- 0.5.0 boss sigils and the Apex Altar (crafted, not drops) --------------------------------

    /** Used on an Apex Altar: summons a Cinder Tyrant as a contribution-tracked fight. */
    public static final RegistryEntry<Item> CINDER_TYRANT_SIGIL = ITEMS.register("cinder_tyrant_sigil",
            key -> new SigilItem(new Item.Properties().stacksTo(16).setId(key), SigilItem.Kind.CINDER_TYRANT));

    /** Used on an Apex Altar: summons a Rime Matriarch. */
    public static final RegistryEntry<Item> RIME_MATRIARCH_SIGIL = ITEMS.register("rime_matriarch_sigil",
            key -> new SigilItem(new Item.Properties().stacksTo(16).setId(key), SigilItem.Kind.RIME_MATRIARCH));

    /** Used on an Apex Altar: summons a Bloom Sovereign. */
    public static final RegistryEntry<Item> BLOOM_SOVEREIGN_SIGIL = ITEMS.register("bloom_sovereign_sigil",
            key -> new SigilItem(new Item.Properties().stacksTo(16).setId(key), SigilItem.Kind.BLOOM_SOVEREIGN));

    /** Used on an Apex Altar: summons a Facet Colossus. */
    public static final RegistryEntry<Item> FACET_COLOSSUS_SIGIL = ITEMS.register("facet_colossus_sigil",
            key -> new SigilItem(new Item.Properties().stacksTo(16).setId(key), SigilItem.Kind.FACET_COLOSSUS));

    /** The Apex Altar's block item. */
    public static final RegistryEntry<Item> APEX_ALTAR = ITEMS.register("apex_altar",
            key -> new BlockItem(ModBlocks.APEX_ALTAR.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    /**
     * Terraforming Drone deployment shell — the one item here that is <b>not</b> a drop.
     *
     * <p>It is a crafted deployable: right-click it to unfold a drone bound to you (see
     * {@code item/DroneShellItem}), and shift-interact that drone with an empty hand to get the shell
     * back. It lives in this class because there is no third item registry worth having, but it is
     * kept out of {@link #DROPS} and tagged as a <b>tool</b> rather than a material, so Core's item
     * highlighting gives it the tool border alongside the spawn eggs.
     */
    public static final RegistryEntry<Item> DRONE_SHELL = ITEMS.register("drone_shell",
            key -> new DroneShellItem(new Item.Properties().stacksTo(4).setId(key)));

    /**
     * Mount saddle: the owner uses it on a tamed mount. Its own item, never the
     * vanilla saddle, so there is one code path on every Minecraft line. Crafted, not a drop.
     */
    public static final RegistryEntry<Item> CREATURE_SADDLE = ITEMS.register("creature_saddle",
            key -> new Item(new Item.Properties().stacksTo(1).setId(key)));


    // --- 0.5.0 habitat block items ---------------------------------------------------------------

    public static final RegistryEntry<Item> NEST = ITEMS.register("nest",
            key -> new BlockItem(ModBlocks.NEST.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    // living ecosystem
    public static final RegistryEntry<Item> WILD_NEST = ITEMS.register("wild_nest",
            key -> new BlockItem(ModBlocks.WILD_NEST.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    public static final RegistryEntry<Item> FEEDING_TROUGH = ITEMS.register("feeding_trough",
            key -> new BlockItem(ModBlocks.FEEDING_TROUGH.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    public static final RegistryEntry<Item> INCUBATOR = ITEMS.register("incubator",
            key -> new BlockItem(ModBlocks.INCUBATOR.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    public static final RegistryEntry<Item> LURE_BEACON = ITEMS.register("lure_beacon",
            key -> new BlockItem(ModBlocks.LURE_BEACON.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    public static final RegistryEntry<Item> SONIC_WARD = ITEMS.register("sonic_ward",
            key -> new BlockItem(ModBlocks.SONIC_WARD.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    public static final RegistryEntry<Item> TERRARIUM = ITEMS.register("terrarium",
            key -> new BlockItem(ModBlocks.TERRARIUM.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    public static final RegistryEntry<Item> TROPHY_PLAQUE = ITEMS.register("trophy_plaque",
            key -> new BlockItem(ModBlocks.TROPHY_PLAQUE.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));

    // --- 0.5.0 Capture Pod and creature gear ---------------------------------------------------

    /** Captures a small tameable creature (no owner stored) and releases it on a block. */
    public static final RegistryEntry<Item> CAPTURE_POD = ITEMS.register("capture_pod",
            key -> new CapturePodItem(new Item.Properties().stacksTo(1).setId(key)));
    public static final RegistryEntry<Item> MIRROR_SHIELD = gear("mirror_shield", GearKind.MIRROR_SHIELD);
    public static final RegistryEntry<Item> LURKER_CLOAK = gear("lurker_cloak", GearKind.LURKER_CLOAK);
    public static final RegistryEntry<Item> BLINK_CHARM = gear("blink_charm", GearKind.BLINK_CHARM);
    public static final RegistryEntry<Item> RIME_FLASK = gear("rime_flask", GearKind.RIME_FLASK);
    public static final RegistryEntry<Item> HEAT_GLAND_GREAVES = gear("heat_gland_greaves", GearKind.HEAT_GLAND_GREAVES);
    public static final RegistryEntry<Item> GRAVITON_BOOTS = gear("graviton_boots", GearKind.GRAVITON_BOOTS);
    public static final RegistryEntry<Item> RESONANT_WHISTLE = gear("resonant_whistle", GearKind.RESONANT_WHISTLE);
    public static final RegistryEntry<Item> CHITIN_BULWARK = gear("chitin_bulwark", GearKind.CHITIN_BULWARK);
    public static final RegistryEntry<Item> BLOOM_AMULET = gear("bloom_amulet", GearKind.BLOOM_AMULET);

    // --- Titans: what they leave, the horn that calls a hunt, and what is made from them ---------

    /** A slab of titan hide. */
    public static final RegistryEntry<Item> TITAN_PLATE = ITEMS.register("titan_plate",
            key -> new Item(new Item.Properties().rarity(Rarity.RARE).setId(key)));
    /** A cord of titan sinew. */
    public static final RegistryEntry<Item> TITAN_SINEW = ITEMS.register("titan_sinew",
            key -> new Item(new Item.Properties().rarity(Rarity.RARE).setId(key)));
    /** A piece of a Skyrafter's sail. */
    public static final RegistryEntry<Item> SKY_SAIL = ITEMS.register("sky_sail",
            key -> new Item(new Item.Properties().rarity(Rarity.RARE).setId(key)));
    public static final RegistryEntry<Item> HUNT_HORN = ITEMS.register("hunt_horn",
            key -> new HuntHornItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).setId(key)));
    public static final RegistryEntry<Item> TITAN_HARNESS = gear("titan_harness", GearKind.TITAN_HARNESS);
    public static final RegistryEntry<Item> TITAN_GLIDER = gear("titan_glider", GearKind.TITAN_GLIDER);

    // --- 0.5.0 creature eggs (traits in custom data, hatched in an Incubator) ----------
    public static final RegistryEntry<Item> LUMEN_MOTH_EGG = ITEMS.register("lumen_moth_egg",
            key -> new Item(new Item.Properties().stacksTo(16).setId(key)));
    public static final RegistryEntry<Item> LODE_TORTOISE_EGG = ITEMS.register("lode_tortoise_egg",
            key -> new Item(new Item.Properties().stacksTo(16).setId(key)));
    public static final RegistryEntry<Item> SLAG_BEETLE_EGG = ITEMS.register("slag_beetle_egg",
            key -> new Item(new Item.Properties().stacksTo(16).setId(key)));
    public static final RegistryEntry<Item> MAGNET_CRAB_EGG = ITEMS.register("magnet_crab_egg",
            key -> new Item(new Item.Properties().stacksTo(16).setId(key)));
    public static final RegistryEntry<Item> SPORE_DRIFTER_EGG = ITEMS.register("spore_drifter_egg",
            key -> new Item(new Item.Properties().stacksTo(16).setId(key)));
    public static final RegistryEntry<Item> VOID_MANTA_EGG = ITEMS.register("void_manta_egg",
            key -> new Item(new Item.Properties().stacksTo(16).setId(key)));

    // --- Conservatory and rare species ----------------------------------------------------------
    public static final RegistryEntry<Item> CONSERVATORY_HEART = ITEMS.register("conservatory_heart",
            key -> new BlockItem(ModBlocks.CONSERVATORY_HEART.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));
    public static final RegistryEntry<Item> FLEECE_MAT = ITEMS.register("fleece_mat",
            key -> new BlockItem(ModBlocks.FLEECE_MAT.get(), new Item.Properties()
                    //? if >=1.21.2 {
                    .useBlockDescriptionPrefix()
                    //?}
                    .setId(key)));
    public static final RegistryEntry<Item> GLIMMER_TUFT = ITEMS.register("glimmer_tuft",
            key -> new Item(new Item.Properties().setId(key)));
    public static final RegistryEntry<Item> OPAL_PLUME = ITEMS.register("opal_plume",
            key -> new Item(new Item.Properties().setId(key)));
    public static final RegistryEntry<Item> CLOUD_FLEECE = ITEMS.register("cloud_fleece",
            key -> new Item(new Item.Properties().setId(key)));
    public static final RegistryEntry<Item> PLUME_BRUSH = ITEMS.register("plume_brush",
            key -> new za.co.neroland.nerocreatures.item.PlumeBrushItem(new Item.Properties()
                    .durability(za.co.neroland.nerocreatures.item.PlumeBrushItem.DURABILITY).setId(key)));
    public static final RegistryEntry<Item> GLIMMER_HARE_EGG = ITEMS.register("glimmer_hare_egg",
            key -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).setId(key)));
    public static final RegistryEntry<Item> OPAL_STRUTTER_EGG = ITEMS.register("opal_strutter_egg",
            key -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).setId(key)));
    public static final RegistryEntry<Item> NIMBUS_CALF_EGG = ITEMS.register("nimbus_calf_egg",
            key -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE).setId(key)));

    /** One gear item: stacks to 1, uncommon, and worn in its slot where it has one (1.21.2+). */
    private static RegistryEntry<Item> gear(String id, GearKind kind) {
        return ITEMS.register(id, key -> {
            Item.Properties properties = new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON);
            //? if >=1.21.2 {
            if (kind.slot() != null) {
                // asset_id = nerocreatures:<id> -> assets/nerocreatures/equipment/<id>.json (the worn layer).
                properties = properties.component(net.minecraft.core.component.DataComponents.EQUIPPABLE,
                        net.minecraft.world.item.equipment.Equippable.builder(kind.slot())
                                //? if >=1.21.4 {
                                .setAsset(net.minecraft.resources.ResourceKey.create(
                                        net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID,
                                        net.minecraft.resources.Identifier.fromNamespaceAndPath(
                                                NeroCreaturesCommon.MOD_ID, id)))
                                //?} else {
                                /*.setModel(net.minecraft.resources.Identifier.fromNamespaceAndPath(
                                        NeroCreaturesCommon.MOD_ID, id))
                                *///?}
                                .build());
            }
            //?}
            return new CreatureGearItem(properties.setId(key), kind);
        });
    }

    /** Every drop, in Drop-Map order — used for the creative tab and by the wiki check. */
    private static final List<RegistryEntry<Item>> DROPS = List.of(
            VOID_ESSENCE, STALKER_HIDE, STALKER_SINEW, REFINED_CRYSTAL, WORM_CHITIN,
            ORE_SLURRY, PLASMA_CELL, CONTRABAND, SALVAGED_CIRCUITRY, ANDROID_CORE,
            LUMEN_DUST, RESONANT_MEMBRANE, LODE_SCUTE, CHARGED_SAND, SLAG_CARAPACE, HEAT_GLAND,
            RIME_WOOL, COOLANT_MILK, CRYO_FANG,
            DRIFTER_SPORES, BLOOM_HEART, MOSSBACK_HIDE, RAW_MOSSBACK, COOKED_MOSSBACK, LEVIATHAN_BARNACLE,
            PRISM_ANTLER, MIRROR_SCALE,
            GRAVITON_NODE, CAPTAINS_LEDGER,
            GLIMMER_TUFT, OPAL_PLUME, CLOUD_FLEECE,
            APEX_TROPHY, MATRIARCH_FROSTCORE, SOVEREIGN_SEED, COLOSSUS_FACET, TYRANT_EMBER,
            TITAN_PLATE, TITAN_SINEW, SKY_SAIL);

    /** Crafted deployables — shown in the creative tab after the drops (sigils, then the altar). */
    private static final List<RegistryEntry<Item>> DEPLOYABLES = List.of(FIELD_SCANNER, DRONE_SHELL, CREATURE_SADDLE, STATIC_JAR,
            CINDER_TYRANT_SIGIL, RIME_MATRIARCH_SIGIL, BLOOM_SOVEREIGN_SIGIL, FACET_COLOSSUS_SIGIL, APEX_ALTAR,
            NEST, WILD_NEST, FEEDING_TROUGH, INCUBATOR, LURE_BEACON, SONIC_WARD, TERRARIUM, TROPHY_PLAQUE,
            LUMEN_MOTH_EGG, LODE_TORTOISE_EGG, SLAG_BEETLE_EGG, MAGNET_CRAB_EGG, SPORE_DRIFTER_EGG, VOID_MANTA_EGG,
            CONSERVATORY_HEART, FLEECE_MAT, PLUME_BRUSH, GLIMMER_HARE_EGG, OPAL_STRUTTER_EGG, NIMBUS_CALF_EGG,
            CAPTURE_POD, MIRROR_SHIELD, LURKER_CLOAK, BLINK_CHARM, RIME_FLASK, HEAT_GLAND_GREAVES, GRAVITON_BOOTS,
            RESONANT_WHISTLE, CHITIN_BULWARK, BLOOM_AMULET,
            HUNT_HORN, TITAN_HARNESS, TITAN_GLIDER);

    private ModItems() {
    }

    /** Forces this class to initialise (and therefore its items to register on Fabric). */
    public static void init() {
    }

    /**
     * The drops, then the deployables, for {@link ModCreativeTab}, unresolved: the tab skips an entry
     * that is not bound in this session.
     */
    public static List<Supplier<? extends ItemLike>> creativeContents() {
        List<Supplier<? extends ItemLike>> contents = new ArrayList<>();
        contents.addAll(DROPS);
        contents.addAll(DEPLOYABLES);
        return contents;
    }
}
