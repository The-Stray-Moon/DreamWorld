package cc.sighs.dreamworld.client;

/**
 * Pure geometry of the dream plane sweep, shared by every target renderer.
 *
 * <p>The plane is vertical. It starts one visible range behind the player and ends one range ahead
 * on the z axis of the sweep, so the player sits in the middle of the travel. Entering moves it
 * along the direction the player faced; waking flips the normal, which makes the same path run
 * backwards over the player.</p>
 *
 * <p>This class deliberately has no Minecraft or rendering types: the target renderer supplies the
 * player position, yaw and render distance, and turns the returned coordinates into its own uniform
 * or vector type. That keeps the geometry identical on every version while the post-chain plumbing
 * stays per target.</p>
 */
public final class DreamPlane {
    private final double startX;
    private final double startY;
    private final double startZ;
    private final double normalX;
    private final double normalZ;
    private final float half;

    /**
     * @param feetX       player X
     * @param feetY       player Y; the plane is vertical, so this only sets the line height
     * @param feetZ       player Z
     * @param yawDegrees  Minecraft yaw (0 = south, 90 = west)
     * @param visibleRange render distance in blocks
     * @param edgeMargin  extra blocks past each edge so the line fully clears the view
     * @param entering    true to sweep forward with the dream, false to sweep back with reality
     */
    public DreamPlane(double feetX, double feetY, double feetZ, float yawDegrees,
            float visibleRange, float edgeMargin, boolean entering) {
        double yaw = Math.toRadians(yawDegrees);
        double facingX = -Math.sin(yaw);
        double facingZ = Math.cos(yaw);
        this.half = visibleRange + edgeMargin;
        this.normalX = entering ? facingX : -facingX;
        this.normalZ = entering ? facingZ : -facingZ;
        this.startX = feetX - normalX * half;
        this.startY = feetY;
        this.startZ = feetZ - normalZ * half;
    }

    /** {@return half of the travel, i.e. one visible range plus the margin} */
    public float half() {
        return half;
    }

    public float normalX() {
        return (float) normalX;
    }

    public float normalZ() {
        return (float) normalZ;
    }

    /** {@return the plane point on the X axis at the given eased travel fraction} */
    public double pointX(float eased) {
        return startX + normalX * (2.0D * half * eased);
    }

    /** {@return the plane point on the Y axis; the plane is vertical, so this is constant} */
    public double pointY() {
        return startY;
    }

    /** {@return the plane point on the Z axis at the given eased travel fraction} */
    public double pointZ(float eased) {
        return startZ + normalZ * (2.0D * half * eased);
    }
}
