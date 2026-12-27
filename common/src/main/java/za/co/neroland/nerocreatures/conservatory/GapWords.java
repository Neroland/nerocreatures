package za.co.neroland.nerocreatures.conservatory;

import java.util.ArrayList;
import java.util.List;

/** Says where a gap is in steps from the heart ("2 above, 3 north"), so nobody needs coordinates. Pure. */
public final class GapWords {

    /** One leg of the way. {@code key} is a lang key taking the number of blocks. */
    public record Step(String key, int blocks) {
    }

    private static final String PREFIX = "screen.nerocreatures.conservatory.step.";

    private GapWords() {
    }

    /** Height first, then the longer of the two level directions. Empty for the heart's own place. */
    public static List<Step> steps(int dx, int dy, int dz) {
        List<Step> steps = new ArrayList<>(3);
        add(steps, dy, "above", "below");
        if (Math.abs(dx) >= Math.abs(dz)) {
            add(steps, dx, "east", "west");
            add(steps, dz, "south", "north");
        } else {
            add(steps, dz, "south", "north");
            add(steps, dx, "east", "west");
        }
        return List.copyOf(steps);
    }

    private static void add(List<Step> steps, int distance, String positive, String negative) {
        if (distance != 0) {
            steps.add(new Step(PREFIX + (distance > 0 ? positive : negative), Math.abs(distance)));
        }
    }
}
