package za.co.neroland.nerocreatures.conservatory;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * The working conservatories of each level, as their hearts last measured them. Memory only: a heart
 * renews its room on every pulse and an entry runs out by itself, so a broken or unloaded heart simply
 * stops counting. Holds block positions and a number, never anything about a player. Server thread only.
 */
public final class ConservatoryRooms {

    /** How long a room stays without being renewed. */
    public static final int TTL_TICKS = 100;

    /** One working room. */
    public record Room(Set<ConservatoryScan.Pos> cells, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
            int comfort, double extraGrowth, long until) {

        public static Room of(Set<ConservatoryScan.Pos> cells, int comfort, double extraGrowth, long until) {
            int minX = Integer.MAX_VALUE;
            int minY = Integer.MAX_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int maxY = Integer.MIN_VALUE;
            int maxZ = Integer.MIN_VALUE;
            for (ConservatoryScan.Pos pos : cells) {
                minX = Math.min(minX, pos.x());
                minY = Math.min(minY, pos.y());
                minZ = Math.min(minZ, pos.z());
                maxX = Math.max(maxX, pos.x());
                maxY = Math.max(maxY, pos.y());
                maxZ = Math.max(maxZ, pos.z());
            }
            return new Room(cells, minX, minY, minZ, maxX, maxY, maxZ, comfort, extraGrowth, until);
        }

        Room renewed(int newComfort, double newGrowth, long newUntil) {
            return new Room(this.cells, this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ,
                    newComfort, newGrowth, newUntil);
        }

        /** Whether a block position is inside; a creature standing on a slab or in a trough counts too. */
        public boolean contains(int x, int y, int z) {
            if (x < this.minX || x > this.maxX || z < this.minZ || z > this.maxZ || y < this.minY - 1
                    || y > this.maxY) {
                return false;
            }
            return this.cells.contains(new ConservatoryScan.Pos(x, y, z))
                    || this.cells.contains(new ConservatoryScan.Pos(x, y + 1, z));
        }
    }

    private static final Map<ServerLevel, Map<BlockPos, Room>> ROOMS = new WeakHashMap<>();

    private ConservatoryRooms() {
    }

    /** A heart's pulse: puts its room on the map, or renews it when the cells are the same. */
    public static Room renew(ServerLevel level, BlockPos heart, Set<ConservatoryScan.Pos> cells, int comfort,
            double extraGrowth) {
        long until = level.getGameTime() + TTL_TICKS;
        Map<BlockPos, Room> rooms = ROOMS.computeIfAbsent(level, key -> new HashMap<>());
        Room old = rooms.get(heart);
        Room room = old != null && old.cells() == cells ? old.renewed(comfort, extraGrowth, until)
                : Room.of(cells, comfort, extraGrowth, until);
        rooms.put(heart.immutable(), room);
        return room;
    }

    public static void clear(ServerLevel level, BlockPos heart) {
        Map<BlockPos, Room> rooms = ROOMS.get(level);
        if (rooms != null && rooms.remove(heart) != null && rooms.isEmpty()) {
            ROOMS.remove(level);
        }
    }

    @Nullable
    private static Room at(ServerLevel level, BlockPos pos) {
        Map<BlockPos, Room> rooms = ROOMS.get(level);
        if (rooms == null) {
            return null; // the common case: one lookup
        }
        long now = level.getGameTime();
        rooms.values().removeIf(room -> room.until() < now);
        for (Room room : rooms.values()) {
            if (room.contains(pos.getX(), pos.getY(), pos.getZ())) {
                return room;
            }
        }
        return null;
    }

    /** The comfort where {@code entity} stands; 0 outside every working conservatory. */
    public static int comfortOf(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return 0;
        }
        Room room = at(level, entity.blockPosition());
        return room == null ? 0 : room.comfort();
    }

    /** How much faster things grow at {@code pos}: 0 outside every working conservatory, 1 is twice as fast. */
    public static double extraGrowthAt(ServerLevel level, BlockPos pos) {
        Room room = at(level, pos);
        return room == null ? 0.0D : room.extraGrowth();
    }

    /** Whether {@code entity} lives in a working conservatory right now. */
    public static boolean shelters(Entity entity) {
        return entity.level() instanceof ServerLevel level && at(level, entity.blockPosition()) != null;
    }
}
