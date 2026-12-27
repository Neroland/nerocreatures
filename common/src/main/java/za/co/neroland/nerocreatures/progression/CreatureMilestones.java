package za.co.neroland.nerocreatures.progression;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import za.co.neroland.nerolandcore.progression.ProgressionGates;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;

/**
 * NeroCreatures' personal milestone records: player-scope Neroland Core gates
 * ({@code data/nerocreatures/neroland_gates/*.json}) opened for a player the first time something
 * notable happens — a pet is tamed, a Terraforming Drone is deployed. They are <b>records</b>, not
 * locks: nothing in NeroCreatures checks them for access, and a quest pack reads them with a
 * read-only {@code gate_open} objective. Re-opening an open gate is a no-op in Core.
 *
 * <p><b>Privacy (POPIA/GDPR):</b> the only player-keyed input is the acting player, who is online
 * and holding the item at that moment. The UUID goes only into
 * {@link ProgressionGates#open(ServerPlayer, Identifier)}; it is never logged or broadcast. The gate
 * rows live in Core's progression store and are erased through Core's shared erasure hook.
 */
public final class CreatureMilestones {

    /** The player tamed their first pet (any tameable species). */
    public static final Identifier FIRST_TAME = gate("first_tame");
    /** The player deployed their first Terraforming Drone from a drone shell. */
    public static final Identifier FIRST_DEPLOY = gate("first_deploy");
    /** The player bred a pair or hatched an egg for the first time (quest pack hook). */
    public static final Identifier FIRST_BREED = gate("first_breed");
    /** The player has hand-tamed 10 creatures over their lifetime (NeroTrophies "Tamer"). */
    public static final Identifier TAMED_10 = gate("tamed/10");
    /** The player has hand-tamed 25 creatures over their lifetime (NeroTrophies "Beastmaster"). */
    public static final Identifier TAMED_25 = gate("tamed/25");
    /** Every species in the Bestiary catalogue is Studied (NeroTrophies "Complete Bestiary"). */
    public static final Identifier BESTIARY_COMPLETE = gate("bestiary/complete");

    // --- living ecosystem ---
    /** The player set foot on a wild nest's ground, or touched one. */
    public static final Identifier FIRST_WILD_NEST = gate("first_wild_nest");
    /** The player came close to a migrating herd. */
    public static final Identifier FIRST_HERD_SEEN = gate("first_herd_seen");

    // Conservatory: a player looked at a working one / hatched a rare species. Records, never locks.
    public static final Identifier FIRST_CONSERVATORY = gate("first_conservatory");
    public static final Identifier FIRST_RARE_SPECIES = gate("first_rare_species");

    /** The player had a share in a called titan hunt that ended with the titan down. */
    public static final Identifier FIRST_TITAN_HUNT = gate("first_titan_hunt");

    /** The same for one kind of titan: {@code titan/<species>}. */
    public static Identifier titan(za.co.neroland.nerocreatures.titan.TitanSpecies species) {
        return gate(species.gatePath());
    }

    private CreatureMilestones() {
    }

    private static Identifier gate(String path) {
        return Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, path);
    }

    /**
     * The tame-count gates a lifetime count has reached, lowest first. Pure, for tests.
     */
    public static java.util.List<Identifier> tameCountGates(int tames) {
        if (tames >= 25) {
            return java.util.List.of(TAMED_10, TAMED_25);
        }
        return tames >= 10 ? java.util.List.of(TAMED_10) : java.util.List.of();
    }

    /**
     * Records {@code gate} for {@code player}. Does nothing for a client-side or non-server player.
     *
     * @return {@code true} if the gate was newly opened
     */
    public static boolean record(Player player, Identifier gate) {
        if (player instanceof ServerPlayer serverPlayer) {
            return ProgressionGates.open(serverPlayer, gate);
        }
        return false;
    }
}
