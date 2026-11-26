package cc.sighs.dreamworld.client;

import java.util.function.BooleanSupplier;

/**
 * The state machine of the dream transition.
 *
 * <p>The transition is a vertical plane in the world: it starts behind the player, sweeps along
 * the direction the player faced when the transition began, and every surface it has passed is
 * shown as the new layer. The plane geometry itself lives in the target renderer, because it needs
 * the camera and the depth buffer; this class owns the timing, the underlying layer flag, the
 * palette and the sound.</p>
 *
 * <p>The underlying world is always drawn as the real layer while the plane moves. The renderer
 * paints the dream side of the plane with the dream palette, which is the only state that can be
 * simulated from either starting point: entering shows the dream as the passed side grows, waking
 * shows the dream as the unpassed side shrinks. Once the plane has covered the visible world, the
 * last {@value #BLEND_TICKS} ticks cross-fade the simulated palette into the real layer palette, so
 * the engine's one-time mesh palette switch cannot be seen.</p>
 *
 * <p>Targets that do not ship the plane renderer never start a transition: {@link
 * #visualDreaming()} then simply mirrors {@link DreamClientState#isDreaming()} and the old
 * instantaneous swap stays in place.</p>
 */
public final class DreamTransition {
    /** Whole animation, in client ticks (six and a half seconds). */
    public static final int DURATION_TICKS = 130;
    /** Ticks of the cross-fade that hides the final palette switch. */
    static final int BLEND_TICKS = 5;
    /** Progress at which the plane has covered the visible world and the blend starts. */
    static final float SWEEP_END = (float) (DURATION_TICKS - BLEND_TICKS) / DURATION_TICKS;
    /**
     * The three speed zones of the sweep.
     *
     * <p>The first quarter of the time is the fast opening, the middle half is the slow zone, and the
     * last quarter is the fast closing. Inside the middle the plane keeps a constant slow speed; the
     * ends ramp linearly to and from it. The opening and closing each cover 35% of the travel and the
     * middle covers 30%, so the line visibly rushes in, lingers and rushes out.</p>
     */
    private static final float OPENING_END = 0.25F;
    private static final float CLOSING_START = 0.75F;
    private static final float SLOW_SPEED = 0.6F;
    /** Peak speed at the ends, solved so the three zones still sum to the full travel. */
    private static final float FAST_SPEED = 4.0F - 3.0F * SLOW_SPEED;

    private static BooleanSupplier rendererReady = () -> false;
    private static Runnable visualChanged = () -> { };
    private static Runnable soundStarted = () -> { };

    private static boolean active;
    private static boolean entering;
    /** The layer the underlying world is drawn with. Always the real layer during the sweep. */
    private static boolean visual;
    private static boolean swapped;
    private static boolean paletteSwapped;
    private static int elapsed;
    private static float progress;
    private static float previousProgress;
    private static int generation;

    private DreamTransition() {
    }

    /**
     * Installs the plane renderer.
     *
     * @param ready           tells whether the post chain and its depth input can run right now
     * @param onVisualChanged called when the underlying layer flips, so the chunk meshes can rebuild
     */
    public static void installRenderer(BooleanSupplier ready, Runnable onVisualChanged) {
        rendererReady = ready == null ? () -> false : ready;
        visualChanged = onVisualChanged == null ? () -> { } : onVisualChanged;
    }

    /** Installs the sound that marks the start of a sweep. */
    public static void installSound(Runnable onStarted) {
        soundStarted = onStarted == null ? () -> { } : onStarted;
    }

    /**
     * Starts a transition toward the given layer.
     *
     * @param enteringDream       whether the target layer is the dream
     * @param dreamPaletteSwapped the palette of the dream that is being covered; waking clears it on
     *                            {@link DreamClientState} before the first frame, so the caller has
     *                            to capture it first
     * @return whether a transition was started; {@code false} means no plane renderer is available
     */
    public static boolean begin(boolean enteringDream, boolean dreamPaletteSwapped) {
        if (!rendererReady.getAsBoolean()) {
            return false;
        }
        active = true;
        entering = enteringDream;
        // The world is rendered as reality for the whole sweep; the renderer paints the dream side.
        visual = false;
        swapped = false;
        paletteSwapped = dreamPaletteSwapped;
        elapsed = 0;
        progress = 0.0F;
        previousProgress = 0.0F;
        generation++;
        soundStarted.run();
        return true;
    }

    /** Advances one client tick; flips the underlying layer when the plane has covered the world. */
    public static void tick() {
        if (!active) {
            return;
        }
        previousProgress = progress;
        // Integer ticks avoid the drift that would otherwise move the phase boundary by a frame.
        elapsed = Math.min(DURATION_TICKS, elapsed + 1);
        progress = (float) elapsed / DURATION_TICKS;
        if (!swapped && progress >= SWEEP_END) {
            swapped = true;
            if (visual != entering) {
                visual = entering;
                visualChanged.run();
            }
        }
        if (elapsed >= DURATION_TICKS) {
            active = false;
            visual = DreamClientState.isDreaming();
            paletteSwapped = DreamClientState.isPaletteSwapped();
        }
    }

    /** Drops the transition without flipping anything; used on disconnect and on shader failure. */
    public static void reset() {
        active = false;
        entering = false;
        visual = false;
        swapped = false;
        paletteSwapped = false;
        elapsed = 0;
        progress = 0.0F;
        previousProgress = 0.0F;
    }

    /** Stops the transition immediately and shows the layer the server already switched to. */
    public static void abort() {
        if (!active) {
            return;
        }
        active = false;
        entering = false;
        swapped = false;
        elapsed = 0;
        progress = 0.0F;
        previousProgress = 0.0F;
        paletteSwapped = DreamClientState.isPaletteSwapped();
        boolean target = DreamClientState.isDreaming();
        if (visual != target) {
            visual = target;
            visualChanged.run();
        }
    }

    /**
     * {@return the layer the renderer should bake into its meshes right now}
     *
     * <p>Non-visual code must keep using {@link DreamClientState#isDreaming()}: patches, collisions
     * and entity tracking switch with the server, not with the plane.</p>
     */
    public static boolean visualDreaming() {
        return active ? visual : DreamClientState.isDreaming();
    }

    /** {@return the palette the visible layer draws with} */
    public static boolean visualPaletteSwapped() {
        return active ? paletteSwapped : DreamClientState.isPaletteSwapped();
    }

    /** {@return whether a sweep is currently running} */
    public static boolean active() {
        return active;
    }

    /** {@return a counter that changes for every started sweep, so the renderer can recapture the plane} */
    public static int generation() {
        return generation;
    }

    /** {@return the transition progress, interpolated over the frame} */
    public static float progress(float partialTick) {
        if (!active) {
            return 1.0F;
        }
        float partial = clamp(partialTick);
        return clamp(previousProgress + (progress - previousProgress) * partial);
    }

    /** {@return how far the plane has travelled, 0 at the player's back and 1 at the end} */
    public static float planeProgress(float progress) {
        return clamp(progress / SWEEP_END);
    }

    /**
     * {@return the eased distance fraction of the plane}
     *
     * <p>Three zones: fast opening (0–25% of the time), slow middle (25–75%), fast closing (75–100%).
     * The plane crosses the player exactly at the 50% mark.</p>
     */
    public static float planeEase(float sweep) {
        float time = clamp(sweep);
        float endShare = (1.0F - SLOW_SPEED * 0.5F) * 0.5F;
        if (time <= OPENING_END) {
            float u = time / OPENING_END;
            // Speed falls linearly from FAST_SPEED to SLOW_SPEED.
            return OPENING_END
                    * (FAST_SPEED * u - (FAST_SPEED - SLOW_SPEED) * u * u * 0.5F);
        }
        if (time >= CLOSING_START) {
            float u = (time - CLOSING_START) / (1.0F - CLOSING_START);
            // Speed rises linearly from SLOW_SPEED back to FAST_SPEED.
            return 1.0F - endShare + (1.0F - CLOSING_START)
                    * (SLOW_SPEED * u + (FAST_SPEED - SLOW_SPEED) * u * u * 0.5F);
        }
        return endShare + SLOW_SPEED * (time - OPENING_END);
    }

    /**
     * {@return how strongly the simulated dream palette is applied}
     *
     * <p>One for the whole sweep, then a short cross-fade to the real layer palette.</p>
     */
    public static float simulation(float progress) {
        if (progress <= SWEEP_END) {
            return 1.0F;
        }
        return 1.0F - clamp((progress - SWEEP_END) / (1.0F - SWEEP_END));
    }

    /** {@return the line intensity; it fades out with the final cross-fade} */
    public static float glow(float progress) {
        return simulation(progress);
    }

    /** {@return +1 when the plane moves into the dream, -1 when it moves back out} */
    public static float direction() {
        return entering ? 1.0F : -1.0F;
    }

    private static float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
