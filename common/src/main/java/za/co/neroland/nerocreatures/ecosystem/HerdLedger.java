package za.co.neroland.nerocreatures.ecosystem;

/**
 * The book of one migrating herd: how many animals it has, and how many of them are standing in the
 * world right now. Every animal is in exactly one of the two columns, so a herd can neither grow nor
 * shrink by walking in and out of sight.
 *
 * <ul>
 *   <li>{@link #takeOut} moves one from the record into the world;</li>
 *   <li>{@link #fold} moves one back (nobody near, chunk unloaded, server stopping);</li>
 *   <li>{@link #lost} strikes one off (killed, tamed, captured, gone to another world).</li>
 * </ul>
 *
 * <p>Animals in the world are never saved with their chunk, so what is written to disk is the sum of both
 * columns ({@link #adults()}, {@link #young()}): a server that stops with a herd in view has the whole
 * herd in the record when it starts again.
 */
public final class HerdLedger {

    private int adultsStored;
    private int youngStored;
    private int adultsOut;
    private int youngOut;

    public HerdLedger(int adults, int young) {
        this.adultsStored = Math.max(0, adults);
        this.youngStored = Math.max(0, young);
    }

    /** All grown animals, in the world or not. This is what is saved. */
    public int adults() {
        return this.adultsStored + this.adultsOut;
    }

    /** All young, in the world or not. This is what is saved. */
    public int young() {
        return this.youngStored + this.youngOut;
    }

    public int total() {
        return this.adults() + this.young();
    }

    public int stored() {
        return this.adultsStored + this.youngStored;
    }

    public int out() {
        return this.adultsOut + this.youngOut;
    }

    /** Whether the next animal to appear is young: the grown ones come first. */
    public boolean nextIsYoung() {
        return this.adultsStored == 0 && this.youngStored > 0;
    }

    /** One animal steps into the world. Returns false, and changes nothing, when none is left. */
    public boolean takeOut(boolean young) {
        if (young ? this.youngStored <= 0 : this.adultsStored <= 0) {
            return false;
        }
        if (young) {
            this.youngStored--;
            this.youngOut++;
        } else {
            this.adultsStored--;
            this.adultsOut++;
        }
        return true;
    }

    /** One animal goes back into the record; it may have grown up while it was out. */
    public void fold(boolean takenYoung, boolean stillYoung) {
        if (this.strike(takenYoung)) {
            if (takenYoung && stillYoung) {
                this.youngStored++;
            } else {
                this.adultsStored++;
            }
        }
    }

    /** One animal leaves the herd for good. */
    public void lost(boolean takenYoung) {
        this.strike(takenYoung);
    }

    private boolean strike(boolean takenYoung) {
        if (takenYoung) {
            if (this.youngOut <= 0) {
                return false;
            }
            this.youngOut--;
        } else {
            if (this.adultsOut <= 0) {
                return false;
            }
            this.adultsOut--;
        }
        return true;
    }

    /** A day passes: the young in the record are grown, and one is born when {@code birth}. */
    public void day(boolean birth) {
        this.adultsStored += this.youngStored;
        this.youngStored = birth ? 1 : 0;
    }

    public boolean empty() {
        return this.total() == 0;
    }
}
