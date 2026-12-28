package za.co.neroland.nerocreatures.demo;

//? if >=26.3 {
import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.block.InventoryHabitatBlockEntity;
import za.co.neroland.nerocreatures.gallery.GalleryDisplays;
import za.co.neroland.nerocreatures.gallery.MenagerieBuilder;
import za.co.neroland.nerocreatures.gallery.MenagerieLayout.Row;
import za.co.neroland.nerocreatures.registry.ModBlocks;

// NeroCreatures' exhibit in a Neroland Core Nero Mods Demo world: seven stops facing the path through the middle of
// the plot. North: the Cinder Tyrant behind glass, a Glacira habitat and three companions and a conservatory with the
// rare species. South: a Greenxertz habitat, three pens of living livestock with a stocked Feeding Trough, and a
// Skyrafter. The habitats and the boss are the ones
// /nerocreatures gallery builds, with their gold demo plates.
// Every creature is a gallery display: no owner, no boss fight, no loot, no population count. Nothing about the
// player is read or stored.
public final class NeroCreaturesDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(74, 35);

    // The north stops face south across the path (z 16 to 18), the south stops face north.
    private static final int NORTH_FRONT = 13;
    private static final int SOUTH_FRONT = 21;

    // Three pens side by side: shared fences every 8 blocks from here, 9 deep.
    private static final int PEN_X = 20;
    private static final int PEN_STEP = 8;
    private static final int PEN_BACK = 30;

    public static void register() {
        try {
            DemoRegistry.register(new NeroCreaturesDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroCreaturesCommon.LOGGER.warn("[NeroCreatures] demo module not registered: {}",
                    e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroCreaturesCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerocreatures.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, "textures/item/apex_trophy.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.nerocreatures.guide.1"),
                Component.translatable("demo.nerocreatures.guide.2"),
                Component.translatable("demo.nerocreatures.guide.3"),
                Component.translatable("demo.nerocreatures.guide.4"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        List<String> missing = new ArrayList<>();
        boss(ctx, missing);
        missing.addAll(MenagerieBuilder.placeBay(ctx.level(), ctx.at(17, 0, NORTH_FRONT), Row.C, "glacira",
                List.of("glacite_wisp", "rime_yak", "frost_lurker")));
        sign(ctx, "glacira", 24, 5, NORTH_FRONT - 2);
        missing.addAll(MenagerieBuilder.placeBay(ctx.level(), ctx.at(33, 0, NORTH_FRONT), Row.C, "mars",
                List.of("strata_hound", "lumen_moth", "dune_loper")));
        sign(ctx, "companions", 40, 5, NORTH_FRONT - 2);
        missing.addAll(MenagerieBuilder.placeBay(ctx.level(), ctx.at(3, 0, SOUTH_FRONT), Row.D, "greenxertz",
                List.of("xertz_forager", "spore_drifter", "bloom_host")));
        sign(ctx, "greenxertz", 10, 5, SOUTH_FRONT + 2);
        pens(ctx, missing);
        missing.addAll(MenagerieBuilder.placeConservatory(ctx.level(), ctx.at(54, 0, NORTH_FRONT)));
        sign(ctx, "conservatory", 61, 7, NORTH_FRONT - 2);
        titan(ctx, missing);
        if (!missing.isEmpty()) {
            NeroCreaturesCommon.LOGGER.warn("[NeroCreatures] demo exhibit is missing: {}", missing);
        }
    }

    // A Skyrafter over its pad, facing the path. A display: no hunt, no boss bar, nothing to hit.
    private static void titan(DemoBuildContext ctx, List<String> missing) {
        fill(ctx, 53, 0, SOUTH_FRONT, 71, 0, 33, Blocks.POLISHED_DIORITE);
        fill(ctx, 54, 0, SOUTH_FRONT + 1, 70, 0, 32, Blocks.GRASS_BLOCK);
        for (int x = 53; x <= 71; x += 6) {
            fill(ctx, x, 0, SOUTH_FRONT, x, 0, SOUTH_FRONT, Blocks.SEA_LANTERN);
            fill(ctx, x, 0, 33, x, 0, 33, Blocks.SEA_LANTERN);
        }
        missing.addAll(MenagerieBuilder.placeTitan(ctx.level(), ctx.at(62, 0, SOUTH_FRONT), "skyrafter", 7, 4.0D));
        sign(ctx, "titan", 62, 3, SOUTH_FRONT + 2);
    }

    // The Cinder Tyrant on its dais: stone behind, a low glass rail on the other three sides, its demo plate outside.
    private static void boss(DemoBuildContext ctx, List<String> missing) {
        missing.addAll(MenagerieBuilder.placeBoss(ctx.level(), ctx.at(8, 0, NORTH_FRONT), "cinder_tyrant_p3"));
        fill(ctx, 3, 1, 0, 13, 7, 0, Blocks.POLISHED_BLACKSTONE_BRICKS);
        fill(ctx, 3, 1, 1, 3, 2, 10, Blocks.GLASS);
        fill(ctx, 13, 1, 1, 13, 2, 10, Blocks.GLASS);
        fill(ctx, 4, 1, 10, 12, 2, 10, Blocks.GLASS);
        for (int x : new int[] {4, 12}) {
            fill(ctx, x, 1, 1, x, 4, 1, Blocks.CRYING_OBSIDIAN);
            fill(ctx, x, 5, 1, x, 5, 1, Blocks.GLOWSTONE);
        }
        sign(ctx, "boss", 8, 7, 8);
    }

    // Living animals behind fences on a flat floor, and the trough outside with what each of them likes.
    private static void pens(DemoBuildContext ctx, List<String> missing) {
        int right = PEN_X + 3 * PEN_STEP;
        fill(ctx, PEN_X, 0, SOUTH_FRONT - 1, right, 0, SOUTH_FRONT - 1, Blocks.DARK_OAK_PLANKS);
        fill(ctx, PEN_X, 0, SOUTH_FRONT, right, 0, PEN_BACK, Blocks.DARK_OAK_PLANKS);
        fill(ctx, PEN_X + 1, 0, SOUTH_FRONT + 1, PEN_X + 7, 0, PEN_BACK - 1, Blocks.SMOOTH_STONE);
        fill(ctx, PEN_X + 9, 0, SOUTH_FRONT + 1, PEN_X + 15, 0, PEN_BACK - 1, Blocks.GRASS_BLOCK);
        fill(ctx, PEN_X + 17, 0, SOUTH_FRONT + 1, PEN_X + 23, 0, PEN_BACK - 1, Blocks.GRASS_BLOCK);
        // Ore and amethyst set into the floor, so nothing in a pen can be climbed.
        Block[] ores = {Blocks.IRON_ORE, Blocks.COPPER_ORE, Blocks.GOLD_ORE,
                Blocks.COAL_ORE};
        for (int i = 0; i < 8; i++) {
            int dx = 1 + (i * 3) % 7;
            int z = SOUTH_FRONT + 1 + i;
            ctx.set(ctx.at(PEN_X + dx, 0, z), ores[i % ores.length].defaultBlockState());
            ctx.set(ctx.at(PEN_X + 16 + dx, 0, z), Blocks.AMETHYST_BLOCK.defaultBlockState());
        }
        for (int x = PEN_X; x <= right; x++) {
            boolean post = (x - PEN_X) % PEN_STEP == 0;
            for (int z = SOUTH_FRONT; z <= PEN_BACK; z++) {
                if (post || z == SOUTH_FRONT || z == PEN_BACK) {
                    ctx.level().setBlockAndUpdate(ctx.at(x, 1, z), Blocks.DARK_OAK_FENCE.defaultBlockState());
                }
            }
            if (post) {
                ctx.set(ctx.at(x, 2, SOUTH_FRONT), Blocks.LANTERN.defaultBlockState());
                ctx.set(ctx.at(x, 2, PEN_BACK), Blocks.LANTERN.defaultBlockState());
            }
        }
        animal(ctx, missing, "lode_tortoise", 23, 24, "\"nerocreatures:nodules\":36000,\"nerocreatures:nodule_family\":3");
        animal(ctx, missing, "lode_tortoise", 25, 27, "\"nerocreatures:nodules\":36000,\"nerocreatures:nodule_family\":6");
        animal(ctx, missing, "mossback", 31, 25, "");
        animal(ctx, missing, "mossback", 34, 27, "");
        animal(ctx, missing, "prism_stag", 39, 24, "\"nerocreatures:antlers\":11000");
        animal(ctx, missing, "prism_stag", 41, 27, "\"nerocreatures:antlers\":6000");
        ctx.label(ctx.at(24, 3, PEN_BACK), Component.translatable("entity.nerocreatures.lode_tortoise"));
        ctx.label(ctx.at(32, 3, PEN_BACK), Component.translatable("entity.nerocreatures.mossback"));
        ctx.label(ctx.at(40, 3, PEN_BACK), Component.translatable("entity.nerocreatures.prism_stag"));

        ctx.level().setBlockAndUpdate(ctx.at(32, 1, SOUTH_FRONT - 1), ModBlocks.FEEDING_TROUGH.get().defaultBlockState());
        if (ctx.level().getBlockEntity(ctx.at(32, 1, SOUTH_FRONT - 1)) instanceof InventoryHabitatBlockEntity trough) {
            trough.stockForGallery(List.of(new ItemStack(Items.MOSS_BLOCK, 16), new ItemStack(Items.SHORT_GRASS, 16),
                    new ItemStack(Items.AMETHYST_SHARD, 16)));
        }
        sign(ctx, "pens", 32, 4, SOUTH_FRONT);
    }

    private static void animal(DemoBuildContext ctx, List<String> missing, String entity, int x, int z, String data) {
        double ox = ctx.origin().getX() + x + 0.5D;
        double oz = ctx.origin().getZ() + z + 0.5D;
        if (GalleryDisplays.penned(ctx.level(), entity, ox, ctx.at(x, 1, z).getY(), oz, 180.0F, data) == null) {
            missing.add(entity);
        }
    }

    private static void fill(DemoBuildContext ctx, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    ctx.set(ctx.at(x, y, z), block.defaultBlockState());
                }
            }
        }
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(ctx.at(x, y, z), List.of(Component.translatable("demo.nerocreatures." + stop + ".title"),
                Component.translatable("demo.nerocreatures." + stop + ".try")));
    }
}
//?}
