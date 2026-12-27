package za.co.neroland.nerocreatures.titan;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The three titans as plain numbers: size, pace, health and where their weak points sit. Pure (no
 * Minecraft class), so {@link TitanRules} and the tests can use it.
 *
 * <p>Places are in the titan's own frame, in blocks from the entity's origin: {@code forward} the way it
 * faces, {@code right} to its right hand, {@code up} the <b>centre</b> of the part. The models put their
 * crystals, knees and sails at the same places ({@code art/models/<id>.json}, one pixel = an eighth of a block).
 */
public enum TitanSpecies {

    /** A walking hill with a crystal back. Stomps. */
    MOUNTAINBACK("mountainback", 500.0D, 0.075D, 7.0D, 0.0D, 7.6D, 0.0D, 6.8D, 3.4D, 1.1D, 28, List.of(
            new Part(3.7D, 2.9D, 6.15D, 2.2D), new Part(3.7D, -2.9D, 6.15D, 2.2D),
            new Part(-0.2D, 2.3D, 7.15D, 2.2D), new Part(0.75D, -2.25D, 7.15D, 2.2D),
            new Part(-4.0D, 0.0D, 6.15D, 2.2D), new Part(-0.45D, -0.25D, 8.7D, 2.2D)),
            List.of(new Part(0.0D, 0.0D, 3.6D, 6.6D), new Part(8.1D, 0.0D, 4.05D, 3.4D))),

    /** Four long legs and a small body far above. Its knees are the way in. */
    STILTSTRIDER("stiltstrider", 450.0D, 0.11D, 9.0D, 0.0D, 5.0D, 9.2D, 14.0D, 3.5D, 1.6D, 24, List.of(
            new Part(1.75D, -2.4D, 5.3D, 2.0D), new Part(1.75D, 2.4D, 5.3D, 2.0D),
            new Part(-1.75D, -2.4D, 5.3D, 2.0D), new Part(-1.75D, 2.4D, 5.3D, 2.0D)),
            List.of(new Part(0.0D, 0.0D, 11.6D, 4.6D))),

    /** A living airship of sails that never lands until its sails are torn. */
    SKYRAFTER("skyrafter", 400.0D, 0.14D, 12.0D, 13.0D, 5.0D, 1.7D, 6.6D, 15.0D, 1.3D, 28, List.of(
            new Part(2.1D, -4.2D, 5.55D, 3.2D), new Part(2.1D, 4.2D, 5.55D, 3.2D),
            new Part(-2.1D, -4.0D, 5.8D, 3.2D), new Part(-2.1D, 4.0D, 5.8D, 3.2D)),
            List.of(new Part(3.8D, 0.0D, 4.4D, 4.2D), new Part(-3.4D, 0.0D, 4.4D, 4.2D)));

    /** One place on the body: a weak point or a piece of hull. {@code size} is a cube's edge. */
    public record Part(double forward, double right, double up, double size) {
    }

    private final String id;
    private final double maxHealth;
    private final double speed;
    private final double stride;
    private final double cruise;
    private final double boxWidth;
    private final double boxBottom;
    private final double boxTop;
    private final double crouch;
    private final double chaseSpeed;
    private final int telegraph;
    private final List<Part> weakPoints;
    private final List<Part> hull;

    TitanSpecies(String id, double maxHealth, double speed, double stride, double cruise, double boxWidth,
            double boxBottom, double boxTop, double crouch, double chaseSpeed, int telegraph,
            List<Part> weakPoints, List<Part> hull) {
        this.id = id;
        this.maxHealth = maxHealth;
        this.speed = speed;
        this.stride = stride;
        this.cruise = cruise;
        this.boxWidth = boxWidth;
        this.boxBottom = boxBottom;
        this.boxTop = boxTop;
        this.crouch = crouch;
        this.chaseSpeed = chaseSpeed;
        this.telegraph = telegraph;
        this.weakPoints = weakPoints;
        this.hull = hull;
    }

    /** The registry path, e.g. {@code mountainback}. */
    public String id() {
        return this.id;
    }

    /** The milestone path of a hunt won against it. */
    public String gatePath() {
        return "titan/" + this.id;
    }

    public double maxHealth() {
        return this.maxHealth;
    }

    /** Blocks a tick when roaming. */
    public double speed() {
        return this.speed;
    }

    /** Blocks a tick when going after somebody. */
    public double chaseSpeed() {
        return this.speed * this.chaseSpeed;
    }

    /** Blocks the body travels in one full walk cycle, so feet do not slide. */
    public double stride() {
        return this.stride;
    }

    /** Height above the ground it travels at; 0 for a walker. */
    public double cruise() {
        return this.cruise;
    }

    public boolean flies() {
        return this.cruise > 0.0D;
    }

    public double boxWidth() {
        return this.boxWidth;
    }

    public double boxBottom() {
        return this.boxBottom;
    }

    public double boxTop() {
        return this.boxTop;
    }

    /** Blocks the whole body comes down by while it is off balance (after a big attack, or staggered). */
    public double crouch() {
        return this.crouch;
    }

    /** Ticks into the model's attack clip at which its blow falls. */
    public int telegraph() {
        return this.telegraph;
    }

    public List<Part> weakPoints() {
        return this.weakPoints;
    }

    /** Solid parts of the body that only pass hits on, so arrows find a body this tall or wide. */
    public List<Part> hull() {
        return this.hull;
    }

    /** The mask with every weak point broken. */
    public int allBroken() {
        return (1 << this.weakPoints.size()) - 1;
    }

    public static Optional<TitanSpecies> byId(String id) {
        String wanted = id == null ? "" : id.toLowerCase(Locale.ROOT);
        for (TitanSpecies species : values()) {
            if (species.id.equals(wanted)) {
                return Optional.of(species);
            }
        }
        return Optional.empty();
    }

    public static boolean isTitan(String id) {
        return byId(id).isPresent();
    }
}
