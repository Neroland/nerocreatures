package za.co.neroland.nerocreatures.conservatory;

import java.util.function.Consumer;

import za.co.neroland.nerocreatures.network.ConservatoryPayload;

/** Where a {@link ConservatoryPayload} lands on the client. Does nothing on a dedicated server. */
public final class ConservatoryClientHook {

    public static volatile Consumer<ConservatoryPayload> open = payload -> { };

    private ConservatoryClientHook() {
    }
}
