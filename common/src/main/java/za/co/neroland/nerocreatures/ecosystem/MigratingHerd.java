package za.co.neroland.nerocreatures.ecosystem;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

/**
 * One migrating herd: its book ({@link HerdLedger}), where it is on its round, and, for as long as somebody is
 * near, the animals standing in the world for it. World data only; no player appears in it.
 *
 * <p><b>Counting.</b> The animals out in the world are not saved with their chunk
 * ({@link EcosystemTie#walksWithHerd}); {@link #settle()} is the one place that decides what became of each and
 * writes it in the book. It runs every second, before every save and whenever an animal is taken up by a player.
 */
final class MigratingHerd {

    private static final Codec<MigrationRules.Stop> STOP = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("x").forGetter(MigrationRules.Stop::x),
            Codec.INT.fieldOf("z").forGetter(MigrationRules.Stop::z)).apply(i, MigrationRules.Stop::new));

    static final Codec<MigratingHerd> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(MigratingHerd::id),
            Codec.STRING.fieldOf("species").forGetter(MigratingHerd::species),
            Codec.INT.fieldOf("adults").forGetter(herd -> herd.ledger.adults()),
            Codec.INT.optionalFieldOf("young", 0).forGetter(herd -> herd.ledger.young()),
            Codec.DOUBLE.fieldOf("x").forGetter(MigratingHerd::x),
            Codec.DOUBLE.fieldOf("z").forGetter(MigratingHerd::z),
            STOP.listOf().fieldOf("stops").forGetter(herd -> herd.stops),
            Codec.INT.optionalFieldOf("next", 0).forGetter(herd -> herd.next),
            Codec.INT.optionalFieldOf("grazing", 0).forGetter(herd -> herd.grazing),
            Codec.LONG.optionalFieldOf("day", 0L).forGetter(herd -> herd.day)).apply(i, MigratingHerd::new));

    /** One animal in the world. */
    private record Member(Mob mob, boolean takenYoung) {
    }

    private final int id;
    private final String species;
    private final HerdLedger ledger;
    private final List<MigrationRules.Stop> stops;
    private double x;
    private double z;
    private int next;
    private int grazing;
    private long day;

    // Session state.
    private final List<Member> members = new ArrayList<>();
    private int blocked;
    private int nextPlace;

    MigratingHerd(int id, String species, int adults, int young, double x, double z, List<MigrationRules.Stop> stops,
            int next, int grazing, long day) {
        this.id = id;
        this.species = species;
        this.ledger = new HerdLedger(adults, young);
        this.x = x;
        this.z = z;
        this.stops = List.copyOf(stops);
        this.next = this.stops.isEmpty() ? 0 : Math.floorMod(next, this.stops.size());
        this.grazing = Math.max(0, grazing);
        this.day = day;
    }

    int id() {
        return this.id;
    }

    String species() {
        return this.species;
    }

    HerdLedger ledger() {
        return this.ledger;
    }

    double x() {
        return this.x;
    }

    double z() {
        return this.z;
    }

    boolean grazing() {
        return this.grazing > 0;
    }

    /** The grazing ground it is heading for, or resting at. */
    MigrationRules.Stop goal() {
        return this.stops.get(this.next);
    }

    /** Whether a saved herd still makes sense. */
    boolean sound() {
        return !this.stops.isEmpty() && !this.ledger.empty() && HerdSpecies.of(this.species) != null;
    }

    double distanceSqr(double px, double pz) {
        return (this.x - px) * (this.x - px) + (this.z - pz) * (this.z - pz);
    }

    // --- members ---------------------------------------------------------------------------

    boolean hasMembers() {
        return !this.members.isEmpty();
    }

    List<Mob> mobs() {
        return this.members.stream().map(Member::mob).toList();
    }

    /** Books {@code mob} out of the record; the caller puts it in the world and calls {@link #giveUp} if that fails. */
    boolean add(Mob mob, boolean young) {
        if (!(mob instanceof EcosystemMember member) || !this.ledger.takeOut(young)) {
            return false;
        }
        member.ecosystemTie().join(this, this.nextPlace);
        this.nextPlace = (this.nextPlace + 1) % 32;
        this.members.add(new Member(mob, young));
        return true;
    }

    /** The world would not have it: back into the record as if it had never been out. */
    void giveUp(Mob mob) {
        this.members.removeIf(member -> {
            if (member.mob() != mob) {
                return false;
            }
            untie(mob);
            this.ledger.fold(member.takenYoung(), member.takenYoung());
            return true;
        });
    }

    /** Writes down what became of every animal that is out. */
    void settle() {
        for (Iterator<Member> it = this.members.iterator(); it.hasNext();) {
            Member member = it.next();
            Mob mob = member.mob();
            Entity.RemovalReason reason = mob.getRemovalReason();
            boolean unloaded = reason == Entity.RemovalReason.UNLOADED_TO_CHUNK;
            switch (MigrationRules.fate(mob.isDeadOrDying(), mob.isRemoved(), unloaded, EcosystemTie.kept(mob))) {
                case STAYS -> {
                }
                case FOLDS -> {
                    it.remove();
                    this.fold(member);
                }
                case LEAVES -> {
                    it.remove();
                    untie(mob);
                    this.ledger.lost(member.takenYoung());
                }
            }
        }
    }

    private void fold(Member member) {
        untie(member.mob());
        this.ledger.fold(member.takenYoung(), member.mob() instanceof AgeableMob ageable && ageable.isBaby());
    }

    private static void untie(Mob mob) {
        if (mob instanceof EcosystemMember member) {
            member.ecosystemTie().leaveHerd();
        }
    }

    /** Takes the animals {@code which} names back into the record and out of the world. */
    void foldAway(java.util.function.Predicate<Mob> which) {
        this.settle();
        for (Iterator<Member> it = this.members.iterator(); it.hasNext();) {
            Member member = it.next();
            if (which.test(member.mob())) {
                it.remove();
                this.fold(member);
                member.mob().discard();
            }
        }
    }

    // --- the road --------------------------------------------------------------------------

    /**
     * One step of the round. While animals are out the herd waits for them; when they cannot keep up for a
     * while it gives up on this way and turns to its next grazing ground.
     *
     * @param open whether the herd may go to a point (not into the sea, not past the border)
     */
    void step(MigrationRules.Ground open) {
        if (this.grazing > 0) {
            this.grazing--;
            if (this.grazing == 0) {
                this.next = MigrationRules.nextStop(this.next, this.stops.size());
            }
            return;
        }
        if (this.lagging()) {
            if (++this.blocked >= MigrationRules.BLOCKED_STEPS) {
                this.turnAway();
            }
            return;
        }
        MigrationRules.Stop goal = this.goal();
        double[] ahead = MigrationRules.ahead(this.x, this.z, goal);
        if (!open.suits((int) Math.floor(ahead[0]), (int) Math.floor(ahead[1]))) {
            // Look at another stop each step; a herd shut in on all sides simply stays and grazes.
            if (++this.blocked >= this.stops.size()) {
                this.blocked = 0;
                this.grazing = MigrationRules.GRAZE_STEPS;
            } else {
                this.next = MigrationRules.nextStop(this.next, this.stops.size());
            }
            return;
        }
        this.blocked = 0;
        double[] to = MigrationRules.step(this.x, this.z, goal);
        this.x = to[0];
        this.z = to[1];
        if (MigrationRules.arrived(this.x, this.z, goal)) {
            this.grazing = MigrationRules.GRAZE_STEPS;
        }
    }

    private void turnAway() {
        this.blocked = 0;
        this.next = MigrationRules.nextStop(this.next, this.stops.size());
        // Start again from where the animals really are.
        double[] middle = this.middle();
        if (middle != null) {
            this.x = middle[0];
            this.z = middle[1];
        }
    }

    private boolean lagging() {
        double[] middle = this.middle();
        return middle != null && this.distanceSqr(middle[0], middle[1])
                > MigrationRules.WAIT_RANGE * MigrationRules.WAIT_RANGE;
    }

    @org.jetbrains.annotations.Nullable
    private double[] middle() {
        if (this.members.isEmpty()) {
            return null;
        }
        double sumX = 0.0D;
        double sumZ = 0.0D;
        for (Member member : this.members) {
            sumX += member.mob().getX();
            sumZ += member.mob().getZ();
        }
        return new double[] {sumX / this.members.size(), sumZ / this.members.size()};
    }

    /** Whether a new day began since the last call. */
    boolean newDay(long today) {
        if (today <= this.day) {
            return false;
        }
        this.day = today;
        return true;
    }
}
