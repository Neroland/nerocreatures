package za.co.neroland.nerocreatures.conservatory;

import java.util.Locale;

/** What a Conservatory Heart has to say about its room. Sent as its ordinal: append only. */
public enum ConservatoryState {
    /** The room counts and this heart tends it. */
    WORKING,
    /** There is a gap somewhere. */
    OPEN,
    /** More room than a heart can tend, or a cave. */
    TOO_BIG,
    /** Hardly any floor. */
    TOO_SMALL,
    /** Closed, but too little glass overhead. */
    DARK_ROOF,
    /** Part of the room is not loaded. */
    UNLOADED,
    /** Another heart already tends this room. */
    SECOND_HEART,
    /** Conservatories are switched off on this server. */
    DISABLED;

    private static final ConservatoryState[] VALUES = values();

    public String key() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static ConservatoryState of(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : UNLOADED;
    }

    /** What a finished scan means. {@code leads} is whether this heart is the one that works here. */
    public static ConservatoryState of(ConservatoryScan.Result result, boolean leads) {
        return switch (result.status()) {
            case OPEN -> OPEN;
            case TOO_BIG -> TOO_BIG;
            case UNLOADED -> UNLOADED;
            case CLOSED -> !leads ? SECOND_HEART
                    : result.columns() < ComfortRules.MIN_COLUMNS ? TOO_SMALL
                    : result.roofPercent() < ComfortRules.MIN_ROOF_PERCENT ? DARK_ROOF : WORKING;
        };
    }
}
