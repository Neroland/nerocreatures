package za.co.neroland.nerocreatures.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
//? if <26.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
*///?}
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.client.ApexAltarRenderer;
import za.co.neroland.nerocreatures.client.HabitatDisplayRenderer;
import za.co.neroland.nerocreatures.client.ClientEntityRenderers;
import za.co.neroland.nerocreatures.client.GalleryCaptureHarness;
import za.co.neroland.nerocreatures.client.bestiary.ClientBestiary;
import za.co.neroland.nerocreatures.client.bestiary.ScannerHud;
import za.co.neroland.nerocreatures.client.particle.CreatureParticle;
import za.co.neroland.nerocreatures.client.particle.CreatureParticles;
import za.co.neroland.nerocreatures.network.CreatureNetwork;
import za.co.neroland.nerocreatures.registry.ModBlockEntities;

/** Fabric client entry point for NeroCreatures. */
public final class NeroCreaturesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        NeroCreaturesCommon.LOGGER.info("[NeroCreatures] Fabric client bootstrap");
        // Clientbound receivers (client-only API) — registered here, off the dedicated server.
        FabricCreatureNetwork.registerClient();

        // Creature renderers, through the shared client seam (Fabric's registry is the sink).
        ClientEntityRenderers.registerAll(new ClientEntityRenderers.Sink() {
            @Override
            public <E extends Entity> void register(EntityType<? extends E> type,
                    EntityRendererProvider<E> provider) {
                //? if >=26.4 {
                // 26.4 keeps entity renderers in a client registry, keyed by the entity type id.
                net.minecraft.core.Registry.register(
                        net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER,
                        net.minecraft.resources.ResourceKey.create(
                                net.minecraft.client.core.registries.ClientRegistries.ENTITY_RENDERER,
                                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type)),
                        provider);
                //?} else {
                /*EntityRendererRegistry.register(type, provider);
                *///?}
            }
        });
        // The Apex Altar's floating sigil (culled; see ApexAltarRenderer). Vanilla's registry, made
        // accessible by Fabric API's transitive access widener.
        //? if >=26.4 {
        blockEntityRenderer(ModBlockEntities.APEX_ALTAR.get(), ApexAltarRenderer::new);
        // Incubator egg, Terrarium capture, Creature Plaque trophy: one shared culled display renderer.
        blockEntityRenderer(ModBlockEntities.INCUBATOR.get(), HabitatDisplayRenderer::new);
        blockEntityRenderer(ModBlockEntities.TERRARIUM.get(), HabitatDisplayRenderer::new);
        blockEntityRenderer(ModBlockEntities.TROPHY_PLAQUE.get(), HabitatDisplayRenderer::new);
        //?} else {
        /*BlockEntityRenderers.register(ModBlockEntities.APEX_ALTAR.get(), ApexAltarRenderer::new);
        // Incubator egg, Terrarium capture, Creature Plaque trophy: one shared culled display renderer.
        BlockEntityRenderers.register(ModBlockEntities.INCUBATOR.get(), HabitatDisplayRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.TERRARIUM.get(), HabitatDisplayRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.TROPHY_PLAQUE.get(), HabitatDisplayRenderer::new);
        *///?}
        // Incubator and Terrarium glass panes are cutout. 26.x picks the chunk layer from the sprite's
        // transparency by itself; 1.21.x Fabric needs the block registered (NeoForge/Forge read the
        // model's render_type instead).
        //? if <1.21.6 {
        /*net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlocks(
                net.minecraft.client.renderer.RenderType.cutout(),
                za.co.neroland.nerocreatures.registry.ModBlocks.INCUBATOR.get(),
                za.co.neroland.nerocreatures.registry.ModBlocks.TERRARIUM.get());
        *///?} else if <26.1 {
        /*net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlocks(
                net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT,
                za.co.neroland.nerocreatures.registry.ModBlocks.INCUBATOR.get(),
                za.co.neroland.nerocreatures.registry.ModBlocks.TERRARIUM.get());
        *///?}

        // Drop any synced mirror caches on leaving a world/server, so one session's state can never
        // be shown in the next (or on a server that does not run NeroCreatures).
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                CreatureNetwork.clearClientCaches());

        // The screenshot harness's pump — counterpart to NeoForge's ClientTickEvent.Post.
        ClientTickEvents.END_CLIENT_TICK.register(client -> GalleryCaptureHarness.tick());

        // Field Scanner and Bestiary: client seams, the open-Bestiary key (unbound), its tick, and
        // the scanner HUD indicator. Fabric API renamed its key and HUD modules over these lines.
        ClientBestiary.install();
        //? if >=26.1 {
        net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(ClientBestiary.OPEN_BESTIARY);
        //?} else {
        /*net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(ClientBestiary.OPEN_BESTIARY);
        *///?}
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientBestiary.tick());
        //? if >=1.21.6 {
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(ScannerHud.LAYER_ID,
                //? if >=26.4 {
                graphics -> ScannerHud.render(graphics));
                //?} else {
                /*(graphics, delta) -> ScannerHud.render(graphics));
                *///?}
        //?} else {
        /*net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register(
                (graphics, delta) -> ScannerHud.render(graphics));
        *///?}
        // The 16 custom particles: one sprite-set provider per type.
        CreatureParticles.registerAll((type, id) ->
                //? if >=26.1 {
                net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(type,
                        sprites -> new CreatureParticle.Provider(sprites, id)));
                //?} else {
                /*net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(type,
                        sprites -> new CreatureParticle.Provider(sprites, id)));
                *///?}
        // Client-side /ncgallery capture tree. Its own dispatcher, and deliberately NOT rooted at
        // "nerocreatures": a shared root would shadow the server-side /nerocreatures tree.
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                GalleryCaptureHarness.registerClientCommands(dispatcher));
    }
    //? if >=26.4 {

    // 26.4 keeps block entity renderers in a client registry, keyed by the block entity type id.
    private static <T extends net.minecraft.world.level.block.entity.BlockEntity,
            S extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState>
            void blockEntityRenderer(net.minecraft.world.level.block.entity.BlockEntityType<? extends T> type,
                    net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<T, S> provider) {
        net.minecraft.core.Registry.register(
                net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                net.minecraft.resources.ResourceKey.create(
                        net.minecraft.client.core.registries.ClientRegistries.BLOCK_ENTITY_RENDERER,
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type)),
                provider);
    }
    //?}
}
