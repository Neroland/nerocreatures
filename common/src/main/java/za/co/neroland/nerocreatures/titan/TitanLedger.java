package za.co.neroland.nerocreatures.titan;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The book of the titans: for every world either the one that roams it or the time the next one comes.
 * The record is the titan. The entity a player sees is only its body, held for as long as somebody is
 * near, and a record hands out at most one body at a time, so there are never two and none gets lost.
 *
 * <p>Pure (no Minecraft class). World data only: nothing here names or points at a player.
 */
public final class TitanLedger {

    /** The titan of one world. Health is a share of full health, so a changed setting never kills one. */
    public record Titan(TitanSpecies species, double x, double z, float heading, double health, int broken, long lastFight) {

        public Titan {
            health = Double.isFinite(health) ? Math.max(0.001D, Math.min(1.0D, health)) : 1.0D;
            broken &= species.allBroken();
            heading = Float.isFinite(heading) ? TitanRules.wrap(heading) : 0.0F;
        }

        public static Titan fresh(TitanSpecies species, double x, double z, float heading) {
            return new Titan(species, x, z, heading, 1.0D, 0, -TitanRules.REGROW_TICKS);
        }

        public Titan at(double newX, double newZ, float newHeading) {
            return new Titan(species, newX, newZ, newHeading, health, broken, lastFight);
        }

        public Titan condition(double newHealth, int newBroken, long newLastFight) {
            return new Titan(species, x, z, heading, newHealth, newBroken, newLastFight);
        }

        /** After {@code ticks} of rest: it heals, and later its broken parts grow back. */
        public Titan rested(long now, long ticks) {
            double healed = TitanRules.healed(health, now, lastFight, ticks);
            int left = broken != 0 && TitanRules.regrown(now, lastFight) ? 0 : broken;
            return healed == health && left == broken ? this : condition(healed, left, lastFight);
        }

        public double distanceSqr(double px, double pz) {
            double dx = x - px;
            double dz = z - pz;
            return dx * dx + dz * dz;
        }
    }

    private final Map<String, Titan> titans = new LinkedHashMap<>();
    private final Map<String, Long> returns = new LinkedHashMap<>();
    /** Which entity is a titan's body right now. Never saved: after a restart no body is left. */
    private final Map<String, UUID> bodies = new LinkedHashMap<>();
    private boolean changed;

    public Optional<Titan> titan(String world) {
        return Optional.ofNullable(this.titans.get(world));
    }

    public Set<String> worlds() {
        return Set.copyOf(this.titans.keySet());
    }

    public Map<String, Titan> titans() {
        return Map.copyOf(this.titans);
    }

    public Map<String, Long> returns() {
        return Map.copyOf(this.returns);
    }

    /** When the next titan may come, if a time is set. */
    public Optional<Long> returnAt(String world) {
        return Optional.ofNullable(this.returns.get(world));
    }

    public void setReturn(String world, long at) {
        if (!this.titans.containsKey(world) && !Long.valueOf(at).equals(this.returns.put(world, at))) {
            this.changed = true;
        }
    }

    /** A new titan arrives. False, and nothing happens, when the world has one. */
    public boolean arrive(String world, Titan titan) {
        if (this.titans.containsKey(world)) {
            return false;
        }
        this.titans.put(world, titan);
        this.returns.remove(world);
        this.changed = true;
        return true;
    }

    /** Writes a titan's new state. False when the world has none (it fell in the meantime). */
    public boolean update(String world, Titan titan) {
        if (!this.titans.containsKey(world)) {
            return false;
        }
        if (!titan.equals(this.titans.put(world, titan))) {
            this.changed = true;
        }
        return true;
    }

    /** The titan is gone for good; the next one comes at {@code returnAt}. False when there was none. */
    public boolean fell(String world, long returnAt) {
        this.bodies.remove(world);
        if (this.titans.remove(world) == null) {
            return false;
        }
        this.returns.put(world, returnAt);
        this.changed = true;
        return true;
    }

    // --- the body ----------------------------------------------------------------------

    /** Claims the body for an entity. False when the world has no titan or another entity is its body. */
    public boolean embody(String world, UUID entity) {
        if (!this.titans.containsKey(world)) {
            return false;
        }
        UUID now = this.bodies.putIfAbsent(world, entity);
        return now == null || now.equals(entity);
    }

    public Optional<UUID> body(String world) {
        return Optional.ofNullable(this.bodies.get(world));
    }

    /** The entity stops being the body (folded, unloaded). The titan itself stays in the book. */
    public void release(String world, UUID entity) {
        this.bodies.remove(world, entity);
    }

    /** Whether anything to save changed since the last call. */
    public boolean takeChanged() {
        boolean was = this.changed;
        this.changed = false;
        return was;
    }

    // --- loading -------------------------------------------------------------------------

    /** Puts a saved titan back; the first one of a world wins. */
    public void load(String world, Titan titan) {
        this.titans.putIfAbsent(world, titan);
        this.returns.remove(world);
    }

    public void loadReturn(String world, long at) {
        if (!this.titans.containsKey(world)) {
            this.returns.put(world, at);
        }
    }
}
