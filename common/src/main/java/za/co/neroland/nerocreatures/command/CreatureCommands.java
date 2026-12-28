package za.co.neroland.nerocreatures.command;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.LevelResource;

import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.boss.BossFights;
import za.co.neroland.nerocreatures.boss.BossSummons;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.data.CreatureExport;
import za.co.neroland.nerocreatures.data.CreatureExportFile;
import za.co.neroland.nerocreatures.entity.base.NeroCreatureEntity;
import za.co.neroland.nerocreatures.entity.tame.TameableCreature;
import za.co.neroland.nerocreatures.registry.ModEntities;
import za.co.neroland.nerocreatures.spawn.CreatureCensus;
import za.co.neroland.nerocreatures.spawn.CreatureSpawns;
import za.co.neroland.nerocreatures.spawn.SpawnRule;
import za.co.neroland.nerocreatures.telemetry.NeroCreaturesTelemetry;
import za.co.neroland.nerolandcore.command.CommandArguments;

/**
 * The {@code /nerocreatures} operator command tree — the server owner's view of, and lever on, the
 * creature layer. Registered identically from all three loaders (NeoForge/Forge
 * {@code RegisterCommandsEvent}, Fabric {@code CommandRegistrationCallback}), so the tree itself
 * lives here in common.
 *
 * <pre>
 * /nerocreatures list                     the roster, with what is loaded in your dimension
 * /nerocreatures caps                     population and ownership caps, and what is using them
 * /nerocreatures summon-boss &lt;boss&gt;       start a contribution-tracked fight where you stand
 * /nerocreatures export &lt;player&gt;          one player's stored NeroCreatures data, as a JSON file
 * /nerocreatures budget [start|stop]      creature tick cost per species (see BudgetCommand)
 * /nerocreatures ecosystem [nest|herd]    the wild here (see EcosystemCommand)
 * /nerocreatures titan [summon|remove]    this world's titan (see TitanCommand)
 * /nerocreatures telemetry-test           fire one synthetic crash-reporting event
 * /nerocreatures gallery [grid|tour [n]|demo <slot>|clear]  the creative Menagerie and its tools
 * </pre>
 *
 * <p>The whole tree is gated at Core's own admin level ({@code Commands.LEVEL_GAMEMASTERS}, i.e.
 * permission level 2), matching {@code /neroland} and {@code /neroquests}. {@code summon-boss} and
 * {@code export} genuinely need it; {@code list} and {@code caps} are harmless, and are held at the
 * same level only so that the tree has one consistent answer to "who may run this".
 * {@code gallery} is gated <em>further</em> — a player, in creative — because it rewrites a
 * hundred-block box; see {@link CreatureGallery}.
 *
 * <p><b>Arguments.</b> A player is a plain string — an online player's name <em>or</em> a raw UUID —
 * rather than an entity selector, because {@code export} must reach players who have <em>left</em>,
 * which a selector cannot. This is the same shape Core's {@code /neroland data erase &lt;uuid&gt;}
 * takes. A boss id without a namespace is read as {@code nerocreatures:}.
 *
 * <h2>Privacy (POPIA/GDPR)</h2>
 *
 * <ul>
 *   <li>Every {@code sendSuccess} passes {@code false} for "broadcast to ops", so output goes to the
 *       invoker alone and player-scoped results stay out of {@code latest.log} under the
 *       {@code logAdminCommands} game rule.</li>
 *   <li>Nothing here logs player identity, and no subcommand prints anything about a player other
 *       than the one named — {@code list} and {@code caps} report world state and configuration
 *       only, never who owns what.</li>
 *   <li><b>{@code export} is the documented data-access path.</b> It writes exactly one player's own
 *       data, and nobody else's — a property of {@code CreatureExport}, not of this presentation —
 *       to a file under the world folder ({@link CreatureExportFile}) and tells the invoker only the
 *       path. Never chat: console and RCON output is copied into the server log, and a long export
 *       would be cut off. It requires operator permission because it is somebody's personal record; a
 *       player asking for their own data asks an operator to run it, exactly as {@code PRIVACY.md}
 *       says.</li>
 * </ul>
 *
 * <p>Server thread only.
 */
public final class CreatureCommands {

    /** Upper bound on the entities {@code list} will count in one dimension. */
    private static final int LIST_SCAN_LIMIT = 2_048;

    private CreatureCommands() {
    }

    // --- tree ---------------------------------------------------------------

    /** Gamemaster-level (op 2) requirement; 1.21.6+ expresses it as a permission check object. */
    private static Predicate<CommandSourceStack> gamemasters() {
        //? if >=1.21.6 {
        //? if >=26.4 {
        return Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(
                net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
        //?} else {
        /*return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
        *///?}
        //?} else {
        /*return source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS);
        *///?}
    }

    /** Builds {@code /nerocreatures …}. Called once per loader from its command-registration hook. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("nerocreatures")
                .requires(gamemasters())
                .then(Commands.literal("list")
                        .executes(ctx -> runSafely(ctx.getSource(), "list",
                                () -> list(ctx.getSource()))))
                .then(Commands.literal("caps")
                        .executes(ctx -> runSafely(ctx.getSource(), "caps",
                                () -> caps(ctx.getSource()))))
                .then(Commands.literal("summon-boss")
                        .then(bossArgument()
                                .executes(ctx -> runSafely(ctx.getSource(), "summon-boss",
                                        () -> summonBoss(ctx)))))
                .then(Commands.literal("export")
                        .then(playerArgument()
                                .executes(ctx -> runSafely(ctx.getSource(), "export",
                                        () -> export(ctx)))))
                .then(BudgetCommand.node())
                .then(EcosystemCommand.node())
                .then(TitanCommand.node())
                .then(Commands.literal("telemetry-test")
                        .executes(ctx -> runSafely(ctx.getSource(), "telemetry-test",
                                () -> telemetryTest(ctx.getSource()))))
                // Creative-only showcase scene. The player and creative checks both live in the body
                // (CreatureGallery.requireCreativePlayer): Minecraft 26.4 accepts only permission
                // checks in `requires`, and a `requires` predicate is evaluated when the tree is sent
                // to the client rather than when the command runs.
                .then(Commands.literal("gallery")
                        .executes(ctx -> runSafely(ctx.getSource(), "gallery",
                                () -> CreatureGallery.build(ctx.getSource())))
                        .then(Commands.literal("grid")
                                .executes(ctx -> runSafely(ctx.getSource(), "gallery grid",
                                        () -> CreatureGallery.grid(ctx.getSource()))))
                        .then(Commands.literal("tour")
                                .executes(ctx -> runSafely(ctx.getSource(), "gallery tour",
                                        () -> CreatureGallery.tour(ctx.getSource(), 1)))
                                .then(Commands.argument("stop", CommandArguments.integer(1,
                                                za.co.neroland.nerocreatures.gallery.MenagerieLayout.TOUR.size()))
                                        .executes(ctx -> runSafely(ctx.getSource(), "gallery tour",
                                                () -> CreatureGallery.tour(ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "stop"))))))
                        .then(Commands.literal("demo")
                                .then(Commands.argument("slot", CommandArguments.word())
                                        .suggests(CommandArguments.suggest((ctx, builder) -> {
                                            for (za.co.neroland.nerocreatures.gallery.MenagerieLayout.Demo demo
                                                    : za.co.neroland.nerocreatures.gallery.MenagerieLayout.DEMOS) {
                                                if (demo.slot().startsWith(builder.getRemaining())) {
                                                    builder.suggest(demo.slot());
                                                }
                                            }
                                            return builder.buildFuture();
                                        }))
                                        .executes(ctx -> runSafely(ctx.getSource(), "gallery demo",
                                                () -> CreatureGallery.demo(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "slot"))))))
                        .then(Commands.literal("clear")
                                .executes(ctx -> runSafely(ctx.getSource(), "gallery clear",
                                        () -> CreatureGallery.clear(ctx.getSource()))))));
    }

    /**
     * {@code <player>} — an online player's name or a raw UUID, suggesting the names of everyone
     * currently online.
     */
    private static RequiredArgumentBuilder<CommandSourceStack, String> playerArgument() {
        return Commands.argument("player", CommandArguments.string())
                .suggests(CommandArguments.suggest((ctx, builder) -> {
                    MinecraftServer server = ctx.getSource().getServer();
                    if (server != null) {
                        String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
                        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
                            String name = online.getName().getString();
                            if (name.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                                builder.suggest(name);
                            }
                        }
                    }
                    return builder.buildFuture();
                }));
    }

    /**
     * {@code <boss>} — a summonable boss id, suggesting the registered set. Greedy because an id
     * contains {@code :}, which Brigadier will not read as a bare word, and because it is always the
     * last argument of its subcommand.
     */
    private static RequiredArgumentBuilder<CommandSourceStack, String> bossArgument() {
        return Commands.argument("boss", CommandArguments.greedyString())
                .suggests(CommandArguments.suggest((ctx, builder) -> {
                    String prefix = builder.getRemaining().toLowerCase(Locale.ROOT);
                    for (Identifier id : BossSummons.bossIds()) {
                        String text = id.toString();
                        if (text.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                            builder.suggest(text);
                        }
                    }
                    return builder.buildFuture();
                }));
    }

    // --- list ---------------------------------------------------------------

    /**
     * The whole registered roster, each line carrying how many of that creature are loaded in the
     * invoker's own dimension and the spawn-table lines that place it.
     *
     * <p>The counts come from <b>two bounded queries</b> over the invoker's level (the mod's two
     * class roots, the same pair {@code spawn/CreatureCensus} counts), tallied by type — not one
     * query per creature, which would be twelve passes over the same entity index.
     */
    private static int list(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        if (level == null) {
            return noServer(source);
        }
        Map<Identifier, Integer> loaded = countByType(level);
        List<SpawnRule> rules = CreatureSpawns.rules();
        String dimension = level.dimension().identifier().toString();

        int roster = ModEntities.roster().size();
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.list.header",
                roster, dimension), false);

        for (RegistryEntry<? extends EntityType<? extends Mob>> holder : ModEntities.roster()) {
            EntityType<? extends Mob> type = resolve(holder);
            if (type == null) {
                continue;
            }
            Identifier id = EntityType.getKey(type);
            int here = loaded.getOrDefault(id, 0);
            String spawns = spawnSummary(rules, id.getPath());
            String line = "  " + id + " §7— " + here + " here§r §8" + spawns + "§r";
            source.sendSuccess(() -> Component.literal(line), false);
        }

        int fights = BossFights.activeCount();
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.list.fights", fights),
                false);
        return Command.SINGLE_SUCCESS;
    }

    /** {@code type id → how many are loaded}, over both of the mod's class roots. */
    private static Map<Identifier, Integer> countByType(ServerLevel level) {
        Map<Identifier, Integer> counts = new LinkedHashMap<>();
        List<NeroCreatureEntity> creatures = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(NeroCreatureEntity.class), creature -> !za.co.neroland.nerocreatures.gallery.GalleryDisplays.isDisplay(creature),
                creatures, LIST_SCAN_LIMIT);
        for (NeroCreatureEntity creature : creatures) {
            counts.merge(EntityType.getKey(creature.getType()), 1, Integer::sum);
        }
        List<TameableCreature> pets = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(TameableCreature.class), pet -> !za.co.neroland.nerocreatures.gallery.GalleryDisplays.isDisplay(pet), pets,
                LIST_SCAN_LIMIT);
        for (TameableCreature pet : pets) {
            counts.merge(EntityType.getKey(pet.getType()), 1, Integer::sum);
        }
        return counts;
    }

    /** {@code [dark_biomes w30 1-2, moon_biomes w24 2-4]}, or a note that it never spawns. */
    private static String spawnSummary(List<SpawnRule> rules, String creatureId) {
        StringBuilder out = new StringBuilder();
        for (SpawnRule rule : rules) {
            if (!rule.creatureId().equals(creatureId)) {
                continue;
            }
            out.append(out.isEmpty() ? "[" : ", ")
                    .append(rule.biomeTag().location().getPath())
                    .append(" w").append(rule.weight())
                    .append(' ').append(rule.minGroupSize()).append('-').append(rule.maxGroupSize());
        }
        return out.isEmpty() ? "[no natural spawn]" : out.append(']').toString();
    }

    // --- caps ---------------------------------------------------------------

    /** What the caps are set to and how much of them the invoker's dimension is using. */
    private static int caps(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        if (level == null) {
            return noServer(source);
        }
        int chunkCap = NeroCreaturesConfig.MAX_CREATURES_PER_CHUNK.get();
        int dimensionCap = NeroCreaturesConfig.MAX_CREATURES_PER_DIMENSION.get();
        // Bounded and cached, exactly as the spawn sweep asks it — it counts up to the cap and
        // deliberately says nothing beyond it.
        int inDimension = CreatureCensus.inDimension(level);
        String dimension = level.dimension().identifier().toString();
        BlockPos here = BlockPos.containing(source.getPosition());
        int inChunk = CreatureCensus.countInChunk(level, here);

        source.sendSuccess(() -> Component.translatable("command.nerocreatures.caps.header"), false);
        source.sendSuccess(() -> Component.literal(
                "  §7dimension§r " + dimension + " — " + inDimension + " / " + dimensionCap), false);
        source.sendSuccess(() -> Component.literal(
                "  §7this chunk§r — " + inChunk + " / " + chunkCap), false);
        source.sendSuccess(() -> Component.literal(
                "  §7per player§r — pets " + NeroCreaturesConfig.MAX_PETS_PER_PLAYER.get()
                        + ", drones " + NeroCreaturesConfig.MAX_DRONES_PER_PLAYER.get()), false);
        source.sendSuccess(() -> Component.literal(
                "  §7spawns enabled§r — " + NeroCreaturesConfig.SPAWNS_ENABLED.get()
                        + " §7· weight ×§r" + NeroCreaturesConfig.GLOBAL_SPAWN_WEIGHT_MULTIPLIER.get()),
                false);
        return Command.SINGLE_SUCCESS;
    }

    // --- summon-boss ---------------------------------------------------------

    /**
     * Starts a contribution-tracked fight where the invoker is standing, through the same public
     * {@link BossSummons#summon} API a future NeroEvents raid will use — so what an operator tests
     * with this command is exactly what an event will do.
     *
     * <p>The invoker becomes the fight's initiator when they are a player, which registers them as a
     * zero-damage participant and nothing else. A summon from a command block or the console has no
     * initiator, which is a legitimate "nobody in particular started this".
     */
    private static int summonBoss(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        if (level == null) {
            return noServer(source);
        }
        String raw = StringArgumentType.getString(ctx, "boss").trim();
        Identifier bossId = parseBossId(raw);
        if (bossId == null || !BossSummons.isKnown(bossId)) {
            source.sendFailure(Component.translatable("command.nerocreatures.summon.unknown", raw));
            return 0;
        }
        ServerPlayer initiator = source.getPlayer();
        BlockPos pos = BlockPos.containing(source.getPosition());
        boolean summoned = BossSummons.summon(level, pos, bossId,
                initiator == null ? null : initiator.getUUID()).isPresent();
        if (!summoned) {
            source.sendFailure(Component.translatable("command.nerocreatures.summon.refused"));
            return 0;
        }
        String id = bossId.toString();
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.summon.success", id),
                false);
        return Command.SINGLE_SUCCESS;
    }

    /** Accept a bare path ("cinder_tyrant") as nerocreatures-namespaced, or a full "ns:path". */
    private static Identifier parseBossId(String raw) {
        return Identifier.tryParse(raw.indexOf(':') < 0
                ? NeroCreaturesCommon.MOD_ID + ":" + raw
                : raw);
    }

    // --- export --------------------------------------------------------------

    /**
     * POPIA/GDPR data access: writes exactly one player's own NeroCreatures data as pretty JSON to a
     * file — ownership rows, their own boss contribution, this mod's progression gates, loaded
     * creatures that name them as owner (with any Nest home) and whether an erasure marker exists —
     * and nothing that belongs to anybody else. The invoker is told the path and size only, so nothing
     * personal reaches chat or, from the console, the server log.
     *
     * <p>The content comes from {@link CreatureExport}, whose every section reads by the one player
     * id, so this command cannot accidentally widen what an export contains.
     */
    private static int export(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        if (server == null) {
            return noServer(source);
        }
        UUID player = resolvePlayer(source, server, ctx);
        if (player == null) {
            return 0;
        }
        JsonObject json = CreatureExport.export(server, player);
        String pretty = new GsonBuilder().setPrettyPrinting().create().toJson(json);
        Path worldRoot = server.getWorldPath(LevelResource.ROOT);
        // Old exports expire whenever a new one is made, as well as in the daily sweep.
        za.co.neroland.nerocreatures.data.CreatureData.applyExportRetention(worldRoot, System.currentTimeMillis());
        Path file;
        try {
            file = CreatureExportFile.write(worldRoot, pretty, System.currentTimeMillis());
        } catch (IOException e) {
            // Exception class only: the message holds a file path (POPIA/GDPR).
            NeroCreaturesCommon.LOGGER.warn("[NeroCreatures] Writing a data export failed: {}",
                    e.getClass().getSimpleName());
            source.sendFailure(Component.translatable("command.nerocreatures.export.failed"));
            return 0;
        }
        String where = worldRoot.toAbsolutePath().normalize().relativize(file.toAbsolutePath().normalize())
                .toString().replace('\\', '/');
        int size = pretty.length();
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.export.written", where, size),
                false);
        return Command.SINGLE_SUCCESS;
    }

    // --- telemetry-test -------------------------------------------------------

    /**
     * Fires one synthetic crash-reporting event, to confirm end-to-end reporting on a real jar.
     * Answers honestly when nothing was sent — which, in every build shipped so far, is the case:
     * the DSN is still a placeholder and telemetry is a hard no-op.
     */
    private static int telemetryTest(CommandSourceStack source) {
        if (NeroCreaturesTelemetry.sendTestEvent("command")) {
            source.sendSuccess(() -> Component.translatable("command.nerocreatures.telemetry.sent"),
                    false);
            return Command.SINGLE_SUCCESS;
        }
        source.sendFailure(Component.translatable("command.nerocreatures.telemetry.inactive"));
        return 0;
    }

    // --- argument resolution --------------------------------------------------

    /**
     * The {@code player} argument as a UUID — an online player's name or a raw UUID — or
     * {@code null} after reporting that it named nobody. Offline players are reachable by UUID on
     * purpose: a data-access request must work for somebody who has left.
     */
    private static UUID resolvePlayer(CommandSourceStack source, MinecraftServer server,
            CommandContext<CommandSourceStack> ctx) {
        String raw = StringArgumentType.getString(ctx, "player").trim();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            if (online.getName().getString().equalsIgnoreCase(raw)) {
                return online.getUUID();
            }
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.translatable("command.nerocreatures.player.unknown"));
            return null;
        }
    }

    /** A roster entry's type, or {@code null} if it is not resolvable yet. */
    private static EntityType<? extends Mob> resolve(
            RegistryEntry<? extends EntityType<? extends Mob>> holder) {
        try {
            return holder.get();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static int noServer(CommandSourceStack source) {
        source.sendFailure(Component.translatable("command.nerocreatures.no_server"));
        return 0;
    }

    /**
     * Runs one subcommand body, turning an unexpected failure into a polite message plus an
     * anonymous telemetry event instead of a Brigadier stack trace in chat. The captured context is
     * the subcommand name only — never its arguments, which may name a player.
     */
    static int runSafely(CommandSourceStack source, String subcommand, CommandBody body) {
        try {
            return body.run();
        } catch (RuntimeException e) {
            NeroCreaturesTelemetry.captureHandledException(e, "command", "/nerocreatures " + subcommand);
            // Subcommand and exception class only: the message is free text (POPIA/GDPR).
            NeroCreaturesCommon.LOGGER.error("[NeroCreatures] /nerocreatures {} failed: {}", subcommand,
                    e.getClass().getSimpleName());
            source.sendFailure(Component.translatable("command.nerocreatures.failed", subcommand));
            return 0;
        }
    }

    @FunctionalInterface
    interface CommandBody {

        int run();
    }
}
