package za.co.neroland.nerocreatures.conservatory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

/**
 * Finds the room around a Conservatory Heart: a bounded flood fill that is spread over ticks and works
 * on a {@link Probe}, so it holds no Minecraft class and is unit-tested.
 *
 * <p>The fill starts at the heart and walks through every cell something could stand in. It ends as
 * <ul>
 *   <li>{@link Status#CLOSED}: every way out is a wall, a window or a door (open doors count as shut);</li>
 *   <li>{@link Status#OPEN}: a cell has nothing above it, and {@link Result#hole()} is the gap;</li>
 *   <li>{@link Status#TOO_BIG}: more inside cells than allowed (a cave, a hall);</li>
 *   <li>{@link Status#UNLOADED}: part of the room is not loaded, so nothing can be said yet.</li>
 * </ul>
 *
 * <p>Cost: at most {@code maxCells} visited cells, each probed with its six neighbours once and one look
 * straight up per column that is remembered. Nothing is kept once the result is read.
 */
public final class ConservatoryScan {

    /** What one block is to the fill. */
    public enum Cell {
        /** Nothing there, or something small enough to share the space (furniture, a carpet). */
        AIR(true),
        /** Water: inside, and counted. */
        WATER(true),
        /** A plant that leaves the space open: a flower, a crop, a sapling. */
        PLANT(true),
        /** A Feeding Trough: inside, and remembered. */
        TROUGH(true),
        /** A Conservatory Heart: inside, and remembered. */
        HEART(true),
        /** A plant that fills its block (leaves): a boundary, and counted. */
        HEDGE(false),
        /** A wall. */
        WALL(false),
        /** A wall or roof that lets light in. */
        GLASS(false),
        /** A door, trapdoor or gate, open or shut. */
        DOOR(false),
        /** Not loaded. */
        UNLOADED(false);

        private final boolean open;

        Cell(boolean open) {
            this.open = open;
        }

        /** Whether the fill walks through it. */
        public boolean open() {
            return this.open;
        }
    }

    /** The world as the fill sees it. */
    @FunctionalInterface
    public interface Probe {
        Cell at(int x, int y, int z);
    }

    /** How a scan ended. */
    public enum Status {
        CLOSED, OPEN, TOO_BIG, UNLOADED
    }

    /** One block position. */
    public record Pos(int x, int y, int z) {
        public Pos offset(int dx, int dy, int dz) {
            return new Pos(this.x + dx, this.y + dy, this.z + dz);
        }
    }

    /**
     * What a finished scan found.
     *
     * @param cells       every inside cell
     * @param columns     floor area: how many columns the room has
     * @param roofCells   how many of them end in a roof block
     * @param glassRoof   how many roof blocks let light in
     * @param water       water cells inside
     * @param plants      plant blocks inside or in the walls
     * @param troughs     Feeding Troughs inside
     * @param hearts      hearts inside, the scanning one included
     * @param hole        the first gap, when {@link Status#OPEN}
     */
    public record Result(Status status, Set<Pos> cells, int columns, int roofCells, int glassRoof, int water,
            Set<Pos> plants, List<Pos> troughs, List<Pos> hearts, @Nullable Pos hole) {

        /** Percent of the roof that lets light in. */
        public int roofPercent() {
            return this.roofCells <= 0 ? 0 : this.glassRoof * 100 / this.roofCells;
        }
    }

    /** How far up a cell looks for a roof. */
    public static final int MAX_CEILING = 48;

    /** Marks a column with no roof within reach. */
    private static final int NO_ROOF = Integer.MIN_VALUE;

    private static final int[][] SIDES = {
            {0, 1, 0}, {0, -1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    private final int maxCells;
    /** Visited inside cells in fill order, with the index of the cell each was reached from. */
    private final List<Pos> order = new ArrayList<>();
    private final List<Integer> from = new ArrayList<>();
    private final Set<Pos> seen = new HashSet<>();
    private final Set<Pos> plants = new HashSet<>();
    private final List<Pos> troughs = new ArrayList<>();
    private final List<Pos> hearts = new ArrayList<>();
    /** Per column, the last stretch looked at: its lowest cell and the height of the roof above it. */
    private final Map<Long, int[]> roofs = new HashMap<>();
    private int water;
    private int next;
    @Nullable
    private Result result;

    public ConservatoryScan(Pos heart, int maxCells) {
        this.maxCells = Math.max(1, maxCells);
        this.order.add(heart);
        this.from.add(-1);
        this.seen.add(heart);
    }

    @Nullable
    public Result result() {
        return this.result;
    }

    public boolean done() {
        return this.result != null;
    }

    /** Visits up to {@code budget} more cells. Returns whether the scan is finished. */
    public boolean step(Probe probe, int budget) {
        for (int i = 0; i < budget && this.result == null; i++) {
            if (this.next >= this.order.size()) {
                this.finish(probe);
                break;
            }
            this.visit(probe, this.next++);
        }
        return this.done();
    }

    private void visit(Probe probe, int index) {
        Pos pos = this.order.get(index);
        Cell here = probe.at(pos.x(), pos.y(), pos.z());
        if (here == Cell.UNLOADED) {
            this.end(Status.UNLOADED, null);
            return;
        }
        this.note(here, pos);
        int roof = this.roofAbove(probe, pos);
        if (roof == NO_ROOF) {
            this.end(Status.OPEN, this.gap(probe, index));
            return;
        }
        for (int[] side : SIDES) {
            Pos beside = pos.offset(side[0], side[1], side[2]);
            if (this.seen.contains(beside)) {
                continue;
            }
            Cell cell = probe.at(beside.x(), beside.y(), beside.z());
            if (cell == Cell.UNLOADED) {
                this.end(Status.UNLOADED, null);
                return;
            }
            if (!cell.open()) {
                if (cell == Cell.HEDGE) {
                    this.plants.add(beside);
                }
                continue;
            }
            if (this.order.size() >= this.maxCells) {
                this.end(Status.TOO_BIG, null);
                return;
            }
            this.seen.add(beside);
            this.order.add(beside);
            this.from.add(index);
        }
    }

    private void note(Cell cell, Pos pos) {
        switch (cell) {
            case WATER -> this.water++;
            case PLANT -> this.plants.add(pos);
            case TROUGH -> this.troughs.add(pos);
            case HEART -> this.hearts.add(pos);
            default -> {
            }
        }
    }

    /** The height of the first block above {@code pos} that is not open, or {@link #NO_ROOF}. */
    private int roofAbove(Probe probe, Pos pos) {
        long column = column(pos);
        int[] known = this.roofs.get(column);
        if (known != null && pos.y() >= known[0] && pos.y() < known[1]) {
            return known[1];
        }
        for (int dy = 1; dy <= MAX_CEILING; dy++) {
            int y = pos.y() + dy;
            if (known != null && y == known[0]) {
                known[0] = pos.y();
                return known[1];
            }
            // An unloaded cell is met by the fill itself; here it only must not read as sky.
            if (!probe.at(pos.x(), y, pos.z()).open()) {
                this.roofs.put(column, new int[] {pos.y(), y});
                return y;
            }
        }
        return NO_ROOF;
    }

    private static long column(Pos pos) {
        return ((long) pos.x() << 32) ^ (pos.z() & 0xFFFFFFFFL);
    }

    /**
     * The gap that led to the open cell at {@code index}. The cell it was reached from still had a roof,
     * so either that cell stands in the gap of a wall, or the roof is missing above the open cell.
     */
    private Pos gap(Probe probe, int index) {
        Pos open = this.order.get(index);
        int parentIndex = this.from.get(index);
        if (parentIndex < 0) {
            return open.offset(0, 1, 0);
        }
        Pos parent = this.order.get(parentIndex);
        int dx = open.x() - parent.x();
        int dz = open.z() - parent.z();
        if (dx == 0 && dz == 0) {
            return parent;
        }
        boolean lintel = !probe.at(parent.x(), parent.y() + 1, parent.z()).open();
        boolean jambs = !probe.at(parent.x() + dz, parent.y(), parent.z() + dx).open()
                && !probe.at(parent.x() - dz, parent.y(), parent.z() - dx).open();
        if (parentIndex > 0 && (lintel || jambs)) {
            return parent;
        }
        int roof = this.roofAbove(probe, parent);
        return new Pos(open.x(), roof == NO_ROOF ? open.y() + 1 : roof, open.z());
    }

    private void finish(Probe probe) {
        Map<Long, Pos> tops = new HashMap<>();
        for (Pos pos : this.order) {
            long key = column(pos);
            Pos top = tops.get(key);
            if (top == null || pos.y() > top.y()) {
                tops.put(key, pos);
            }
        }
        int glass = 0;
        for (Pos top : tops.values()) {
            Cell roof = probe.at(top.x(), top.y() + 1, top.z());
            if (roof == Cell.GLASS || roof == Cell.HEDGE) {
                glass++;
            }
        }
        this.result = new Result(Status.CLOSED, Set.copyOf(this.seen), tops.size(), tops.size(), glass, this.water,
                Set.copyOf(this.plants), List.copyOf(this.troughs), List.copyOf(this.hearts), null);
    }

    private void end(Status status, @Nullable Pos hole) {
        this.result = new Result(status, Set.of(), 0, 0, 0, 0, Set.of(), List.of(), List.of(), hole);
    }
}
