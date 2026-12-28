package za.co.neroland.nerocreatures.gallery;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerocreatures.bestiary.BestiaryCatalog;
import za.co.neroland.nerocreatures.bestiary.BestiaryProgress;
import za.co.neroland.nerocreatures.block.ConservatoryHeartBlock;
import za.co.neroland.nerocreatures.client.bestiary.BestiaryScreen;
import za.co.neroland.nerocreatures.client.bestiary.ClientBestiary;
import za.co.neroland.nerocreatures.entity.titan.TitanEntity;
import za.co.neroland.nerocreatures.entity.titan.TitanWeakPoint;
import za.co.neroland.nerocreatures.titan.TitanSpecies;
import za.co.neroland.nerocreatures.titan.Titans;

/**
 * DEV ONLY. Plays the wild side of the mod in a real client: the three titan hunts, a wild nest and its guardians, a
 * walking herd, a finished conservatory, the titan gear and the Bestiary. It fails when one of them does not do its
 * job, and writes a picture of each. Run it with {@code ./gradlew :fabric:26.4.1:testEcosystem}.
 */
public final class EcosystemClientGameTest implements FabricClientGameTest {

    private static final String LOG = "[NeroCreatures ecosystem test] ";
    /** Where feet stand in the flat test world. */
    private static final int FLOOR = -60;

    private ClientGameTestContext context;
    private TestSingleplayerContext world;

    @Override
    public void runTest(ClientGameTestContext game) {
        if (!Boolean.getBoolean("neroland.ecosystem.test")) {
            return;
        }
        this.context = game;
        try (TestSingleplayerContext made = game.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setAllowCommands(true);
        }).create()) {
            this.world = made;
            made.getConnection().waitForChunksRender();
            game.getInput().resizeWindow(1920, 1080);
            game.runOnClient(mc -> {
                mc.options.bobView().set(false);
                mc.options.renderDistance().set(12);
                if (!mc.gui.hud.isHidden()) {
                    mc.gui.hud.toggle();
                }
            });
            this.command("weather clear");
            this.command("time set noon");
            this.command("gamerule spawn_mobs false");
            this.command("difficulty normal");
            this.part("conservatory", this::conservatory);
            this.part("nest", this::nest);
            this.part("herd", this::herd);
            this.part("gear", this::gear);
            this.part("titans", () -> {
                for (TitanSpecies species : TitanSpecies.values()) {
                    this.hunt(species);
                }
            });
            this.part("bestiary", this::bestiary);
            this.part("gallery", this::gallery);
            System.out.println(LOG + "all checks passed");
        }
    }

    private void part(String name, Runnable run) {
        String wanted = System.getProperty("neroland.ecosystem.parts", "");
        if (wanted.isBlank() || List.of(wanted.split(",")).contains(name)) {
            run.run();
        }
    }

    // --- titans -----------------------------------------------------------------------------------

    private void hunt(TitanSpecies species) {
        String id = species.id();
        Vec3 home = new Vec3(400.5D + species.ordinal() * 200.0D, FLOOR + 6.0D, 0.5D);
        this.move(home, 0.0F, 5.0F, 100);
        this.clientCommand("nerocreatures titan summon " + id);
        this.stay(home, 0.0F, 5.0F, 20);
        this.check(id + " stands in the world", this.server(server -> titan(server) != null));
        this.film(species, -1, 60);
        this.shot(id + "_walking");
        int points = this.server(server -> points(server).size());
        this.check(id + " has " + species.weakPoints().size() + " weak points, found " + points,
                points == species.weakPoints().size());
        double before = this.server(server -> titan(server).getY());
        // Out of reach of the hands, but well within earshot.
        this.command("item replace entity @a weapon.mainhand with nerocreatures:hunt_horn");
        this.context.waitTicks(5);
        this.context.runOnClient(mc -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        this.film(species, -1, 20);
        this.check(id + ": the horn calls the hunt", this.server(server -> Titans.hunted(level(server))));

        this.strike(species, 0);
        if (species.weakPoints().size() > 4) {
            this.strike(species, 1);
        }
        this.check(id + ": the first weak point broke", this.server(server -> titan(server).isBroken(0)));
        this.check(id + " still keeps its balance", !this.server(server -> titan(server).isStaggered()));
        this.film(species, -1, 25);
        this.shot(id + "_weak_point_broken");
        this.context.runOnClient(mc -> mc.gui.hud.toggle());
        this.film(species, -1, 10);
        this.shot(id + "_hunt_bar");
        this.context.runOnClient(mc -> mc.gui.hud.toggle());

        for (int i = 0; i < species.weakPoints().size(); i++) {
            this.strike(species, i);
        }
        this.check(id + " is staggered once every weak point is broken", this.server(server -> titan(server).isStaggered()));
        this.film(species, -1, 80);
        this.shot(id + "_staggered");
        if (species.flies()) {
            double now = this.server(server -> titan(server).getY());
            this.check(id + " came down (" + before + " to " + now + ")", now < before - species.cruise() * 0.6D);
        }

        Vec3 fallen = this.server(server -> titan(server).position());
        for (int i = 0; i < 60 && this.server(server -> titan(server) != null && titan(server).isAlive()); i++) {
            this.act(server -> {
                TitanEntity titan = titan(server);
                ServerPlayer player = player(server);
                titan.hurtServer(level(server), level(server).damageSources().playerAttack(player), 60.0F);
            });
            this.stay(home, 0.0F, 5.0F, 11);
        }
        this.stay(home, 0.0F, 5.0F, 40);
        this.check(id + " is gone after its fall", this.server(server -> titan(server) == null && points(server).isEmpty()));
        String drops = this.server(server -> level(server).getEntitiesOfClass(ItemEntity.class,
                new AABB(BlockPos.containing(fallen)).inflate(48.0D)).stream()
                .map(item -> BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).getPath()).sorted().toList().toString());
        System.out.println(LOG + id + " dropped " + drops);
        this.check(id + " dropped its loot: " + drops, drops.contains("titan_plate") || drops.contains("sky_sail"));
        this.check(id + ": the hunt is over", !this.server(server -> Titans.hunted(level(server))));
        this.check(id + ": the hunt is a milestone", this.server(server -> za.co.neroland.nerolandcore.progression.ProgressionGates
                .isOpen(player(server), za.co.neroland.nerocreatures.progression.CreatureMilestones.titan(species))));
        this.command("kill @e[type=item]");
    }

    /** Hits one weak point, as the player, until it breaks. */
    private void strike(TitanSpecies species, int index) {
        for (int i = 0; i < 40 && !this.server(server -> titan(server).isBroken(index)); i++) {
            this.act(server -> {
                ServerPlayer player = player(server);
                Vec3 at = titan(server).placeOf(species.weakPoints().get(index));
                TitanWeakPoint point = points(server).stream()
                        .min(java.util.Comparator.comparingDouble(p -> p.getBoundingBox().getCenter().distanceToSqr(at)))
                        .orElseThrow();
                point.hurtServer(level(server), level(server).damageSources().playerAttack(player), 6.0F);
            });
            this.film(species, -1, 10);
        }
        this.check(species.id() + ": weak point " + index + " breaks", this.server(server -> titan(server).isBroken(index)));
    }

    /** Keeps the camera beside the titan and on it, far enough to see all of it. */
    private void film(TitanSpecies species, double side, int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (i % 2 == 0) {
                double[] at = this.server(server -> {
                    TitanEntity t = titan(server);
                    return t == null ? null : new double[] {t.getX(), t.getY(), t.getZ(), t.getYRot()};
                });
                if (at != null) {
                    double angle = Math.toRadians(at[3] + 48.0D * -side);
                    double far = 19.0D;
                    double x = at[0] - Math.sin(angle) * far;
                    double z = at[2] + Math.cos(angle) * far;
                    double y = FLOOR + (species.flies() ? 5.0D : 4.0D);
                    double middle = at[1] + (species.boxBottom() + species.boxTop()) * 0.5D;
                    float yaw = (float) Math.toDegrees(Math.atan2(-(at[0] - x), at[2] - z));
                    float pitch = (float) -Math.toDegrees(Math.atan2(middle - y - 1.62D, far));
                    this.context.runOnClient(mc -> pin(mc, new Vec3(x, y, z), yaw, pitch));
                }
            }
            this.context.waitTick();
        }
    }

    // --- nests and herds --------------------------------------------------------------------------

    private void nest() {
        Vec3 home = new Vec3(100.5D, FLOOR, 0.5D);
        BlockPos nest = BlockPos.containing(home);
        this.move(home, 0.0F, 20.0F, 60);
        this.clientCommand("nerocreatures ecosystem nest lunar_stalker");
        this.stay(home.add(0.0D, 3.0D, -7.0D), 0.0F, 25.0F, 5);
        this.check("the nest stands", this.server(server ->
                level(server).getBlockState(nest).is(BuiltInRegistries.BLOCK.getValue(id("wild_nest")))));
        for (int i = 0; i < 3; i++) {
            this.command("summon nerocreatures:lunar_stalker " + (98 + i * 2) + " " + FLOOR + " " + (4 - i % 2));
        }
        // A nest looks round for strays every five seconds.
        this.stay(home.add(0.0D, 3.0D, -7.0D), 0.0F, 25.0F, 130);
        this.shot("wild_nest");
        this.check("nobody is angry yet", this.server(server -> hunters(server, nest).isEmpty()));

        this.command("gamemode survival @a");
        this.command("effect give @a minecraft:resistance 60 4 true");
        this.act(server -> {
            ServerPlayer player = player(server);
            BlockState state = level(server).getBlockState(nest);
            state.useWithoutItem(level(server), player,
                    new BlockHitResult(Vec3.atCenterOf(nest), Direction.UP, nest, false));
        });
        boolean woke = false;
        for (int i = 0; i < 40 && !woke; i++) {
            this.stay(home.add(0.0D, 0.0D, -5.0D), 0.0F, 15.0F, 5);
            woke = !this.server(server -> hunters(server, nest).isEmpty());
        }
        this.check("the guardians of the nest go for an egg thief", woke);
        this.shot("nest_guardians");
        this.command("gamemode creative @a");
        this.command("kill @e[type=nerocreatures:lunar_stalker]");
    }

    private static List<Mob> hunters(net.minecraft.server.MinecraftServer server, BlockPos nest) {
        return level(server).getEntitiesOfClass(Mob.class, new AABB(nest).inflate(32.0D),
                mob -> mob.getTarget() instanceof ServerPlayer);
    }

    private void herd() {
        Vec3 home = new Vec3(200.5D, FLOOR, 0.5D);
        this.move(home, 0.0F, 20.0F, 60);
        this.clientCommand("nerocreatures ecosystem herd mossback");
        // The animals never appear under somebody's nose, so stand back for a few seconds.
        this.stay(home.add(0.0D, 8.0D, -30.0D), 0.0F, 15.0F, 160);
        int size = this.server(server -> level(server).getEntitiesOfClass(Entity.class,
                new AABB(BlockPos.containing(home)).inflate(32.0D),
                e -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("mossback")).size());
        this.check("a herd of " + size + " walks", size >= 3);
        this.shot("herd_far");
        Vec3 middle = this.server(server -> {
            List<Entity> herd = level(server).getEntitiesOfClass(Entity.class,
                    new AABB(BlockPos.containing(home)).inflate(48.0D),
                    e -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("mossback"));
            Vec3 sum = Vec3.ZERO;
            for (Entity e : herd) {
                sum = sum.add(e.position());
            }
            return sum.scale(1.0D / herd.size());
        });
        this.stay(new Vec3(middle.x, FLOOR + 5.0D, middle.z - 12.0D), 0.0F, 22.0F, 20);
        this.shot("herd");
        this.command("kill @e[type=nerocreatures:mossback]");
    }

    // --- the conservatory ---------------------------------------------------------------------------

    private void conservatory() {
        Vec3 home = new Vec3(5.5D, FLOOR + 3.0D, -9.5D);
        this.move(home, 0.0F, 12.0F, 40);
        int y = FLOOR;
        this.command("fill 0 " + y + " 0 10 " + (y + 5) + " 9 minecraft:glass hollow");
        this.command("fill 0 " + (y - 1) + " 0 10 " + (y - 1) + " 9 minecraft:grass_block");
        this.command("fill 1 " + y + " 1 9 " + y + " 8 minecraft:air");
        this.command("setblock 5 " + y + " 0 minecraft:oak_door[facing=north,half=lower]");
        this.command("setblock 5 " + (y + 1) + " 0 minecraft:oak_door[facing=north,half=upper]");
        String[] plants = {"fern", "poppy", "azure_bluet", "allium", "cornflower", "oxeye_daisy"};
        for (int i = 0; i < plants.length; i++) {
            this.command("setblock " + (i < 3 ? 1 + i : 5 + i - 1) + " " + y + " " + (i % 2 == 0 ? 7 : 6) + " minecraft:" + plants[i]);
        }
        this.command("setblock 2 " + (y - 1) + " 3 minecraft:water");
        this.command("setblock 5 " + y + " 7 nerocreatures:conservatory_heart");
        this.command("setblock 7 " + y + " 2 nerocreatures:feeding_trough");
        this.command("setblock 4 " + y + " 6 nerocreatures:fleece_mat");
        this.command("setblock 6 " + y + " 6 nerocreatures:fleece_mat");
        this.command("summon nerocreatures:nimbus_calf 4 " + y + " 3");
        this.command("summon nerocreatures:glimmer_hare 7 " + y + " 4");
        this.command("summon nerocreatures:opal_strutter 3 " + y + " 5");
        BlockPos heart = new BlockPos(5, y, 7);
        this.stay(home, 0.0F, 12.0F, 260);
        this.check("the heart is awake", this.server(server ->
                level(server).getBlockState(heart).getValue(ConservatoryHeartBlock.LIT)));
        this.shot("conservatory");
        Vec3 inside = new Vec3(5.5D, y, 4.0D);
        this.move(inside, 0.0F, 30.0F, 10);
        this.context.runOnClient(mc -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(heart), Direction.UP, heart, false)));
        this.context.waitTicks(60);
        this.check("the heart shows its room", this.context.computeOnClient(mc -> mc.gui.screen() != null));
        this.shot("conservatory_screen");
        this.close();
        // One pane out: it goes to sleep and says where.
        this.command("setblock 9 " + (y + 5) + " 1 minecraft:air");
        this.stay(home, 0.0F, 12.0F, 260);
        this.check("a hole in the roof puts the heart to sleep", !this.server(server ->
                level(server).getBlockState(heart).getValue(ConservatoryHeartBlock.LIT)));
        this.command("setblock 9 " + (y + 5) + " 1 minecraft:glass");
    }

    // --- worn gear -----------------------------------------------------------------------------------

    private void gear() {
        Vec3 home = new Vec3(300.5D, FLOOR, 0.5D);
        this.move(home, 0.0F, 5.0F, 60);
        this.command("item replace entity @a armor.chest with nerocreatures:titan_harness");
        this.context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        this.stay(home, 30.0F, 5.0F, 20);
        this.shot("titan_harness_worn");
        this.command("item replace entity @a armor.chest with nerocreatures:titan_glider");
        this.context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        this.stay(home, 0.0F, 10.0F, 20);
        this.shot("glider_worn");

        Vec3 high = home.add(0.0D, 34.0D, 0.0D);
        this.stay(high, 0.0F, 15.0F, 20);
        this.command("gamemode survival @a");
        this.context.runOnClient(mc -> mc.player.getAbilities().flying = false);
        this.context.waitTicks(60);
        this.shot("gliding");
        Vec3 now = this.server(server -> player(server).position());
        this.check("the glider carries its wearer: " + (now.z - home.z) + " along, " + (high.y - now.y) + " down",
                now.z - home.z > 8.0D && high.y - now.y < 22.0D);
        this.context.waitTicks(200);
        float health = this.server(server -> player(server).getHealth());
        this.check("the wearer lands unhurt, health " + health, health >= 19.0F);
        this.command("gamemode creative @a");
        this.command("item replace entity @a armor.chest with minecraft:air");
        this.context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    // --- the book --------------------------------------------------------------------------------------

    private void bestiary() {
        List<String> pages = BestiaryCatalog.entries().stream().map(BestiaryCatalog.Entry::id).toList();
        this.act(server -> {
            for (String page : pages) {
                BestiaryProgress.entryOf(BuiltInRegistries.ENTITY_TYPE.getValue(id(page)))
                        .ifPresent(entry -> BestiaryProgress.scan(player(server), entry));
            }
        });
        this.context.waitTicks(20);
        for (String page : List.of("mountainback", "stiltstrider", "skyrafter", "nimbus_calf", "opal_strutter", "glimmer_hare")) {
            this.check(page + " is in the Bestiary", pages.contains(page));
        }
        for (String page : pages) {
            this.context.runOnClient(mc -> {
                turnTo(page);
                mc.setScreenAndShow(new BestiaryScreen());
            });
            this.context.waitTicks(30);
            this.check(page + " is drawn", this.context.computeOnClient(mc -> drawn(mc.gui.screen())));
            this.shot("bestiary_" + page);
            this.close();
        }
    }

    /** Whether the open book could draw every model it was asked for. */
    private static boolean drawn(Object screen) {
        try {
            java.lang.reflect.Field failed = BestiaryScreen.class.getDeclaredField("failed");
            failed.setAccessible(true);
            return screen instanceof BestiaryScreen && ((java.util.Set<?>) failed.get(screen)).isEmpty();
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("the Bestiary does not say which models failed", e);
        }
    }

    /** The book opens where it was closed; this is where the test says it was. */
    private static void turnTo(String page) {
        try {
            java.lang.reflect.Field last = ClientBestiary.class.getDeclaredField("lastOpen");
            last.setAccessible(true);
            last.set(null, page);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("the Bestiary does not remember its page", e);
        }
    }

    // --- the gallery goes away again -------------------------------------------------------------------

    private void gallery() {
        Vec3 home = new Vec3(1200.5D, FLOOR, 0.5D);
        this.move(home, 180.0F, 5.0F, 100);
        this.clientCommand("nerocreatures gallery");
        this.stay(home, 180.0F, 5.0F, 400);
        int shown = this.server(EcosystemClientGameTest::ours);
        this.check("the gallery shows " + shown, shown > 100);
        this.check("a gallery titan is no titan of this world", this.server(server -> Titans.body(level(server)).isEmpty()));
        this.clientCommand("nerocreatures gallery clear");
        this.stay(home, 180.0F, 5.0F, 300);
        int left = this.server(EcosystemClientGameTest::ours);
        this.check("clearing the gallery leaves nothing, found " + left, left == 0);
    }

    private static int ours(net.minecraft.server.MinecraftServer server) {
        int count = 0;
        for (Entity entity : level(server).getAllEntities()) {
            if (entity.getX() > 1000.0D && !(entity instanceof ServerPlayer)
                    && (BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals("nerocreatures")
                            || GalleryDisplays.isDisplay(entity))) {
                count++;
            }
        }
        return count;
    }

    // --- helpers --------------------------------------------------------------------------------------------

    private static net.minecraft.resources.Identifier id(String path) {
        return net.minecraft.resources.Identifier.fromNamespaceAndPath("nerocreatures", path);
    }

    private static ServerLevel level(net.minecraft.server.MinecraftServer server) {
        return server.overworld();
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static TitanEntity titan(net.minecraft.server.MinecraftServer server) {
        return Titans.body(level(server)).orElse(null);
    }

    private static List<TitanWeakPoint> points(net.minecraft.server.MinecraftServer server) {
        List<TitanWeakPoint> out = new java.util.ArrayList<>();
        for (Entity entity : level(server).getAllEntities()) {
            if (entity instanceof TitanWeakPoint point && point.isWeakPoint() && !point.isRemoved()) {
                out.add(point);
            }
        }
        return out;
    }

    private void check(String what, boolean ok) {
        System.out.println(LOG + (ok ? "ok: " : "FAILED: ") + what);
        if (!ok) {
            this.shot("failed");
            throw new AssertionError(what);
        }
    }

    private <T> T server(Function<net.minecraft.server.MinecraftServer, T> question) {
        return this.world.getServer().computeOnServer(question::apply);
    }

    private void act(Consumer<net.minecraft.server.MinecraftServer> action) {
        this.world.getServer().runOnServer(action::accept);
    }

    private void command(String command) {
        this.world.getServer().runCommand(command);
    }

    private void clientCommand(String command) {
        this.context.runOnClient(mc -> mc.player.connection.sendCommand(command));
        this.world.getConnection().waitForServerboundPackets();
    }

    private void close() {
        this.context.runOnClient(mc -> {
            mc.player.closeContainer();
            if (mc.gui.screen() != null) {
                mc.setScreenAndShow(null);
            }
        });
        this.context.waitTicks(3);
    }

    private void shot(String name) {
        String out = System.getProperty("neroland.ecosystem.outDir");
        Path dir = out == null || out.isBlank()
                ? FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve("ecosystem") : Path.of(out);
        this.context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1920, 1080)
                .withDestinationDir(dir));
        System.out.println(LOG + "wrote " + name + ".png");
    }

    /** Goes somewhere far: the server moves the player first, then the chunks are waited for. */
    private void move(Vec3 at, float yaw, float pitch, int ticks) {
        this.command("tp @a " + at.x + " " + at.y + " " + at.z + " " + yaw + " " + pitch);
        this.context.waitTicks(3);
        this.stay(at, yaw, pitch, ticks);
        try {
            this.world.getConnection().waitForChunksRender(400);
        } catch (AssertionError e) {
            System.out.println(LOG + "chunks did not finish rendering in time; going on");
        }
    }

    private void stay(Vec3 at, float yaw, float pitch, int ticks) {
        for (int i = 0; i <= ticks; i++) {
            this.context.runOnClient(mc -> pin(mc, at, yaw, pitch));
            this.context.waitTick();
        }
    }

    private static void pin(Minecraft mc, Vec3 at, float yaw, float pitch) {
        if (mc.player == null) {
            return;
        }
        if (mc.player.getAbilities().mayfly) {
            mc.player.getAbilities().flying = true;
        }
        mc.player.snapTo(at.x, at.y, at.z, yaw, pitch);
        mc.player.setDeltaMovement(Vec3.ZERO);
    }
}
