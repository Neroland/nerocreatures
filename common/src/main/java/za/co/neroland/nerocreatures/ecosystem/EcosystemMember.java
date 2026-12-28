package za.co.neroland.nerocreatures.ecosystem;

/** A creature that can belong to a wild nest or a migrating herd: both NeroCreatures creature bases. */
public interface EcosystemMember {

    /** This creature's ties to the living world around it. Never null. */
    EcosystemTie ecosystemTie();
}
