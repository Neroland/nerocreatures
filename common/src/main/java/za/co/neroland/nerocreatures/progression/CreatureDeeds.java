package za.co.neroland.nerocreatures.progression;

import java.util.List;
import java.util.UUID;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.deed.Deed;
import za.co.neroland.nerolandcore.deed.Deeds;

import za.co.neroland.nerocreatures.NeroCreaturesCommon;

/**
 * What NeroCreatures tells Neroland Core's deeds each time a player does it, so that another mod (NeroTrophies' Trophy
 * Seasons) can count it. Nothing is stored here and no player is logged. The ids are a public contract: never rename one.
 */
public final class CreatureDeeds {

    /** Had a share in a called titan hunt that was won. */
    public static final Identifier TITAN_FELLED = id("titan_felled");
    /** Had a share in beating a summoned boss. */
    public static final Identifier BOSS_BEATEN = id("boss_beaten");
    /** Tamed a pet, a mount or a grazer. */
    public static final Identifier CREATURE_TAMED = id("creature_tamed");
    /** Bred two creatures, or hatched an egg in an Incubator. */
    public static final Identifier CREATURE_BRED = id("creature_bred");

    public static final List<Identifier> ALL = List.of(TITAN_FELLED, BOSS_BEATEN, CREATURE_TAMED, CREATURE_BRED);

    private CreatureDeeds() {
    }

    /** {@code player}, who may be offline, did {@code deed} once. */
    public static void report(MinecraftServer server, UUID player, Identifier deed) {
        Deeds.report(server, player, deed, 1, Deed.UNTIMED);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroCreaturesCommon.MOD_ID, path);
    }
}
