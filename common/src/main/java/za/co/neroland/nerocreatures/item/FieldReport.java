package za.co.neroland.nerocreatures.item;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/**
 * What the Field Scanner says about the land when it is pointed at the ground. Each feature adds its own
 * line; a line that has nothing to say adds nothing. Server thread only.
 */
public final class FieldReport {

    /** One feature's contribution. Must be cheap and must not load a chunk. */
    @FunctionalInterface
    public interface Line {
        void append(ServerLevel level, BlockPos pos, Consumer<Component> out);
    }

    private static final List<Line> LINES = new CopyOnWriteArrayList<>();

    private FieldReport() {
    }

    public static void register(Line line) {
        LINES.add(line);
    }

    public static List<Line> lines() {
        return List.copyOf(LINES);
    }
}
