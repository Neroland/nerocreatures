package za.co.neroland.nerocreatures.command;

import java.util.Locale;
import java.util.stream.Stream;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import org.jetbrains.annotations.Nullable;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerolandcore.command.CommandArguments;

import za.co.neroland.nerocreatures.ecosystem.BalanceRules;
import za.co.neroland.nerocreatures.ecosystem.HerdSpecies;
import za.co.neroland.nerocreatures.ecosystem.MigratingHerds;
import za.co.neroland.nerocreatures.ecosystem.NestSpecies;
import za.co.neroland.nerocreatures.ecosystem.WildBalance;
import za.co.neroland.nerocreatures.ecosystem.WildNests;

/**
 * {@code /nerocreatures ecosystem}: how the wild is doing where the operator stands, and a way to look at a nest
 * or a herd without waiting for one.
 *
 * <pre>
 * /nerocreatures ecosystem                 the balance here, nests and herds in this dimension
 * /nerocreatures ecosystem nest [species]  builds a wild nest here
 * /nerocreatures ecosystem herd [species]  starts a migrating herd here
 * </pre>
 *
 * <p>Operator-only through the root's permission gate; answers the invoker alone.
 */
final class EcosystemCommand {

    private EcosystemCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> node() {
        return Commands.literal("ecosystem")
                .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "ecosystem", () -> status(ctx.getSource())))
                .then(Commands.literal("nest")
                        .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "ecosystem nest",
                                () -> nest(ctx.getSource(), null)))
                        .then(Commands.argument("species", CommandArguments.word())
                                .suggests(CommandArguments.suggest((ctx, builder) -> suggest(builder,
                                        NestSpecies.all().stream().map(NestSpecies::id))))
                                .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "ecosystem nest",
                                        () -> nest(ctx.getSource(), StringArgumentType.getString(ctx, "species"))))))
                .then(Commands.literal("herd")
                        .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "ecosystem herd",
                                () -> herd(ctx.getSource(), null)))
                        .then(Commands.argument("species", CommandArguments.word())
                                .suggests(CommandArguments.suggest((ctx, builder) -> suggest(builder,
                                        HerdSpecies.ALL.stream().map(HerdSpecies::id))))
                                .executes(ctx -> CreatureCommands.runSafely(ctx.getSource(), "ecosystem herd",
                                        () -> herd(ctx.getSource(), StringArgumentType.getString(ctx, "species"))))));
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
            com.mojang.brigadier.suggestion.SuggestionsBuilder builder, Stream<String> ids) {
        ids.filter(id -> id.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
        return builder.buildFuture();
    }

    private static int status(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BalanceRules.Levels levels = WildBalance.levelsAt(level, BlockPos.containing(source.getPosition()));
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.ecosystem.balance",
                percent(levels.grazers()), Component.translatable(BalanceRules.word(levels.grazers()).key()),
                percent(levels.predators()), Component.translatable(BalanceRules.word(levels.predators()).key())), false);
        int nests = WildNests.count(level);
        int herds = MigratingHerds.count(level);
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.ecosystem.counts", nests, herds), false);
        return 1;
    }

    private static String percent(double level) {
        return String.format(Locale.ROOT, "%.0f", level);
    }

    private static int nest(CommandSourceStack source, @Nullable String id) {
        NestSpecies species = NestSpecies.of(id == null ? "lunar_stalker" : id);
        if (species == null) {
            source.sendFailure(Component.translatable("command.nerocreatures.ecosystem.unknown", id));
            return 0;
        }
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        if (!level.isLoaded(pos) || !level.getBlockState(pos).canBeReplaced()
                || !WildNests.found(level, pos, species, 2)) {
            source.sendFailure(Component.translatable("command.nerocreatures.ecosystem.nest.failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.ecosystem.nest.done", name(species.type())),
                false);
        return 1;
    }

    private static int herd(CommandSourceStack source, @Nullable String id) {
        HerdSpecies species = HerdSpecies.of(id == null ? "mossback" : id);
        if (species == null) {
            source.sendFailure(Component.translatable("command.nerocreatures.ecosystem.unknown", id));
            return 0;
        }
        if (!MigratingHerds.foundAt(source.getLevel(), species, BlockPos.containing(source.getPosition()))) {
            source.sendFailure(Component.translatable("command.nerocreatures.ecosystem.herd.failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.nerocreatures.ecosystem.herd.done", name(species.type())),
                false);
        return 1;
    }

    private static Component name(@Nullable net.minecraft.world.entity.EntityType<?> type) {
        return type == null ? Component.literal("?") : type.getDescription();
    }
}
