package za.co.neroland.nerocreatures.neoforge;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
//? if >=1.20.5 {
import net.neoforged.neoforge.client.event.ClientTickEvent;
//?}
//? if >=1.20.5 <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
*///?}
//? if <1.20.5 {
/*import net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent;
import net.neoforged.neoforge.event.TickEvent;
*///?}
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//? if <26.4 {
/*import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
*///?}
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.nerocreatures.client.ApexAltarRenderer;
import za.co.neroland.nerocreatures.client.HabitatDisplayRenderer;
import za.co.neroland.nerocreatures.client.ClientEntityRenderers;
import za.co.neroland.nerocreatures.client.GalleryCaptureHarness;
import za.co.neroland.nerocreatures.client.bestiary.ClientBestiary;
import za.co.neroland.nerocreatures.client.bestiary.ScannerHud;
import za.co.neroland.nerocreatures.client.particle.CreatureParticle;
import za.co.neroland.nerocreatures.client.particle.CreatureParticles;
import za.co.neroland.nerocreatures.registry.ModBlockEntities;

/**
 * NeoForge client-only wiring. Nothing here runs on a dedicated server: the entry point calls
 * {@link #init(IEventBus)} only when the dist is {@code CLIENT}, so the client classes are never
 * even loaded server-side.
 */
public final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    public static void init(IEventBus modEventBus) {
        //? if >=26.4 {
        // 26.4: renderers and particle providers are client registries, filled through RegisterEvent.
        modEventBus.addListener(NeoForgeClientSetup::onRegisterClient);
        //?} else {
        /*modEventBus.addListener(NeoForgeClientSetup::onRegisterEntityRenderers);
        *///?}
        // The screenshot harness: its per-tick pump on the game bus, and its own client-side command
        // tree. The root is /ncgallery, NOT /nerocreatures — a client root sharing the server root's
        // name shadows the server subtree (see GalleryCaptureHarness).
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> GalleryCaptureHarness.tick());
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                GalleryCaptureHarness.tick();
            }
        });
        *///?}
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                GalleryCaptureHarness.registerClientCommands(event.getDispatcher()));
        // Field Scanner and Bestiary: client seams, the open-Bestiary key (its category registers in
        // ClientBestiary's static initialiser), its tick, and the scanner HUD layer.
        ClientBestiary.install();
        modEventBus.addListener((RegisterKeyMappingsEvent event) -> event.register(ClientBestiary.OPEN_BESTIARY));
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ClientBestiary.tick());
        //?} else {
        /*NeoForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                ClientBestiary.tick();
            }
        });
        *///?}
        //? if >=26.4 {
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterHudLayersEvent event) ->
                event.registerAboveAll(ScannerHud.LAYER_ID, graphics -> ScannerHud.render(graphics)));
        //?} else if >=1.20.5 {
        /*modEventBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAboveAll(ScannerHud.LAYER_ID, (graphics, delta) -> ScannerHud.render(graphics)));
        *///?} else {
        /*modEventBus.addListener((RegisterGuiOverlaysEvent event) ->
                event.registerAboveAll(ScannerHud.LAYER_ID,
                        (gui, graphics, delta, width, height) -> ScannerHud.render(graphics)));
        *///?}
        // The 16 custom particles: one sprite-set provider per type.
        //? if <26.4 {
        /*modEventBus.addListener((RegisterParticleProvidersEvent event) -> CreatureParticles.registerAll((type, id) ->
                event.registerSpriteSet(type, sprites -> new CreatureParticle.Provider(sprites, id))));
        *///?}
    }

    //? if >=26.4 {
    private static void onRegisterClient(net.neoforged.neoforge.registries.RegisterEvent event) {
        event.register(net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER, helper ->
                ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
                    @Override
                    public <E extends Entity> void register(EntityType<? extends E> type,
                            EntityRendererProvider<E> provider) {
                        helper.register(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type),
                                provider);
                    }
                }));
        event.register(net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> {
            // The Apex Altar's floating sigil (culled; see ApexAltarRenderer).
            blockEntityRenderer(helper, ModBlockEntities.APEX_ALTAR.get(), ApexAltarRenderer::new);
            // Incubator egg, Terrarium capture, Creature Plaque trophy: one shared culled display renderer.
            blockEntityRenderer(helper, ModBlockEntities.INCUBATOR.get(), HabitatDisplayRenderer::new);
            blockEntityRenderer(helper, ModBlockEntities.TERRARIUM.get(), HabitatDisplayRenderer::new);
            blockEntityRenderer(helper, ModBlockEntities.TROPHY_PLAQUE.get(), HabitatDisplayRenderer::new);
        });
        // The 16 custom particles: one sprite-set provider per type (sprite-backed providers go through
        // NeoForge's ParticleResources.instantiateSpriteParticleRegistration).
        event.register(net.minecraft.client.core.registries.ClientRegistries.PARTICLE_PROVIDER, helper ->
                CreatureParticles.registerAll((type, id) -> helper.register(
                        net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE.getKey(type),
                        net.minecraft.client.particle.ParticleResources.instantiateSpriteParticleRegistration(
                                type, sprites -> new CreatureParticle.Provider(sprites, id)))));
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState>
            void blockEntityRenderer(net.neoforged.neoforge.registries.RegisterEvent.RegisterHelper<
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>> helper,
                    net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        helper.register(net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }
    //?} else {
    /*private static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
            @Override
            public <E extends Entity> void register(EntityType<? extends E> type,
                    EntityRendererProvider<E> provider) {
                event.registerEntityRenderer(type, provider);
            }
        });
        // The Apex Altar's floating sigil (culled; see ApexAltarRenderer).
        event.registerBlockEntityRenderer(ModBlockEntities.APEX_ALTAR.get(), ApexAltarRenderer::new);
        // Incubator egg, Terrarium capture, Creature Plaque trophy: one shared culled display renderer.
        event.registerBlockEntityRenderer(ModBlockEntities.INCUBATOR.get(), HabitatDisplayRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TERRARIUM.get(), HabitatDisplayRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TROPHY_PLAQUE.get(), HabitatDisplayRenderer::new);
    }
    *///?}
}
