package za.co.neroland.nerocreatures.item;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;
import za.co.neroland.nerocreatures.config.NeroCreaturesConfig;
import za.co.neroland.nerocreatures.registry.ModSounds;

/**
 * The Field Scanner's report on the country round its user, given when the scanner is held up with no creature
 * in its sights. Every feature with something to say registers a {@link Line}.
 *
 * <p>The report goes to the one player who asked for it and is kept nowhere.
 */
public final class FieldReport {

    /** One feature's part of the report: nothing, one line or a few, each a plain sentence. */
    @FunctionalInterface
    public interface Line {
        void append(ServerLevel level, BlockPos pos, Consumer<Component> out);
    }

    private static final int MAX_LINES = 12;

    private static final List<Line> LINES = new CopyOnWriteArrayList<>();

    private FieldReport() {
    }

    /** Call from common init. */
    public static void register(Line line) {
        LINES.add(line);
    }

    /** Tells {@code player} about the country where they stand. False when there was nothing to tell. */
    public static boolean give(ServerPlayer player) {
        if (!NeroCreaturesConfig.FIELD_REPORTS.get() || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        List<Component> report = new ArrayList<>();
        for (Line line : LINES) {
            try {
                line.append(level, player.blockPosition(), report::add);
            } catch (RuntimeException e) {
                NeroCreaturesCommon.LOGGER.debug("A field report line failed ({})", e.getClass().getSimpleName());
            }
        }
        if (report.isEmpty()) {
            return false;
        }
        player.sendSystemMessage(Component.translatable("report.nerocreatures.title").withStyle(ChatFormatting.AQUA),
                false);
        for (Component line : report.subList(0, Math.min(MAX_LINES, report.size()))) {
            player.sendSystemMessage(Component.literal(" ").append(line).withStyle(ChatFormatting.GRAY), false);
        }
        ModSounds.FIELD_SCANNER_SCAN.play(level, player.getX(), player.getY(), player.getZ(), SoundSource.PLAYERS);
        return true;
    }
}
