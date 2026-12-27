package za.co.neroland.nerocreatures.command;

import java.util.Optional;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.titan.TitanLedger;
import za.co.neroland.nerocreatures.titan.TitanRules;
import za.co.neroland.nerocreatures.titan.TitanSpecies;
import za.co.neroland.nerocreatures.titan.TitanState;
import za.co.neroland.nerocreatures.titan.Titans;
import za.co.neroland.nerolandcore.command.CommandArguments;

/**
 * {@code /nerocreatures titan}: the titan of the world the command is run in.
 *
 * <pre>
 * /nerocreatures titan                    which titan roams here, where and how it is
 * /nerocreatures titan summon &lt;species&gt;   puts a titan down 48 blocks ahead, if the world has none
 * /nerocreatures titan remove             takes it away: no loot, no event
 * </pre>
 *
 * <p>Operator-only through the root. It tells about the titan and never about a player: a hunt shows as a
 * yes or no, without who called it or who has joined.
 */
final class TitanCommand {

    /** Far enough that nobody stands inside it. */
    private static final double SUMMON_DISTANCE = 48.0D;

    private TitanCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("titan")
                .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "titan", () -> status(ctx.getSource())))
                .then(Commands.literal("status")
                        .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "titan", () -> status(ctx.getSource()))))
                .then(Commands.literal("summon")
                        .then(Commands.argument("species", CommandArguments.word())
                                .suggests(CommandArguments.suggest((ctx, builder) -> {
                                    for (TitanSpecies species : TitanSpecies.values()) {
                                        if (species.id().startsWith(builder.getRemainingLowerCase())) {
                                            builder.suggest(species.id());
                                        }
                                    }
                                    return builder.buildFuture();
                                }))
                                .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "titan summon",
                                        () -> summon(ctx.getSource(), StringArgumentType.getString(ctx, "species"))))))
                .then(Commands.literal("remove")
                        .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "titan remove", () -> remove(ctx.getSource()))));
    }

    private static int status(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        if (!NeroCreaturesConfig.TITANS_ENABLED.get()) {
            source.sendSuccess(() -> Component.translatable("command.nerocreatures.titan.off"), false);
            return 0;
        }
        TitanLedger ledger = TitanState.get(source.getServer()).ledger();
        String world = level.dimension().identifier().toString();
        Optional<TitanLedger.Titan> found = ledger.titan(world);
        if (found.isEmpty()) {
            long days = ledger.returnAt(world).map(at -> Math.max(0L, at - level.getGameTime())).orElse(-1L);
            source.sendSuccess(() -> days < 0L ? Component.translatable("command.nerocreatures.titan.none")
                    : Component.translatable("command.nerocreatures.titan.returns",
                            String.format(java.util.Locale.ROOT, "%.1f", days / (double) TitanRules.DAY_TICKS)), false);
            return 0;
        }
        TitanLedger.Titan titan = found.get();
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.titan.status", name(titan.species()),
                (int) Math.floor(titan.x()), (int) Math.floor(titan.z()), (int) Math.ceil(titan.health() * 100.0D),
                Integer.bitCount(titan.broken()), titan.species().weakPoints().size()), false);
        source.sendSuccess(() -> Component.translatable(Titans.body(level).isPresent()
                ? "command.nerocreatures.titan.seen" : "command.nerocreatures.titan.unseen"), false);
        if (Titans.hunted(level)) {
            source.sendSuccess(() -> Component.translatable("command.nerocreatures.titan.hunted"), false);
        }
        return 1;
    }

    private static int summon(CommandSourceStack source, String id) {
        Optional<TitanSpecies> species = TitanSpecies.byId(id);
        if (species.isEmpty()) {
            source.sendFailure(Component.translatable("command.nerocreatures.titan.unknown", id));
            return 0;
        }
        if (!NeroCreaturesConfig.TITANS_ENABLED.get()) {
            source.sendFailure(Component.translatable("command.nerocreatures.titan.off"));
            return 0;
        }
        float yaw = source.getRotation().y;
        double x = TitanRules.worldX(source.getPosition().x, yaw, SUMMON_DISTANCE, 0.0D);
        double z = TitanRules.worldZ(source.getPosition().z, yaw, SUMMON_DISTANCE, 0.0D);
        if (!Titans.summon(source.getLevel(), species.get(), x, z, yaw + 90.0F)) {
            source.sendFailure(Component.translatable("command.nerocreatures.titan.taken"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.titan.summoned", name(species.get())), false);
        return 1;
    }

    private static int remove(CommandSourceStack source) {
        if (!Titans.remove(source.getLevel())) {
            source.sendFailure(Component.translatable("command.nerocreatures.titan.none"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.titan.removed"), false);
        return 1;
    }

    private static Component name(TitanSpecies species) {
        return Component.translatable("entity.nerocreatures." + species.id());
    }
}
