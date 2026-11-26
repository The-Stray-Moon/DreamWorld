package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.spi.DreamColorMode;
import cc.sighs.dreamworld.spi.DreamPlatform;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;

/**
 * Client-only dream state, written by {@link DWClientPayloadHandler} and read by renderers.
 */
public final class DreamClientState {
    /**
     * Colour of the dream sky, rgb(73, 128, 146).
     *
     * <p>Used by the sky renderer. The water palette keeps its own scheme colour, so this is the
     * only place the sky's exact tone is defined.</p>
     */
    public static final net.minecraft.world.phys.Vec3 SKY_COLOR =
            new net.minecraft.world.phys.Vec3(73.0D / 255.0D, 128.0D / 255.0D, 146.0D / 255.0D);

    private static volatile boolean dreaming;
    /** Whether the server has told this client which layer it should show in this session. */
    private static volatile boolean dreamStateKnown;
    /** Whether the real layer already has an anchor bound. */
    private static volatile boolean realAnchorBound;
    /** Whether the dream layer already has an anchor bound. */
    private static volatile boolean dreamAnchorBound;
    /** Colour mode chosen for the current dream entry. */
    private static volatile boolean paletteSwapped;
    private static volatile List<BlockPos> graffiti = List.of();
    private static volatile int maxTunnelsPerGraffiti = 5;
    private static volatile java.util.Set<java.util.UUID> dreamers = java.util.Set.of();
    private static volatile java.util.Set<Integer> dreamEntityIds = java.util.Set.of();

    private DreamClientState() {
    }

    public static boolean isDreaming() {
        return dreaming;
    }

    public static void setDreaming(boolean value) {
        if (value && !dreaming) {
            DreamColorMode mode = DreamPlatform.get().config().colorMode();
            paletteSwapped = mode.swaps(ThreadLocalRandom.current().nextBoolean());
        } else if (!value) {
            paletteSwapped = false;
        }
        dreaming = value;
        dreamStateKnown = true;
    }

    /** {@return whether this dream entry swaps the terrain and water hue wheels} */
    public static boolean isPaletteSwapped() {
        return paletteSwapped;
    }

    /**
     * {@return whether the server has already said which layer this client should show}
     *
     * <p>Until that packet arrives the client knows nothing about the dream, so it cannot simulate
     * the body without simulating the wrong layer.</p>
     */
    public static boolean isDreamStateKnown() {
        return dreamStateKnown;
    }

    public static List<BlockPos> graffiti() {
        return graffiti;
    }

    /** {@return how many tunnels one graffiti may form, mirrored from the server config} */
    public static int maxTunnelsPerGraffiti() {
        return maxTunnelsPerGraffiti;
    }

    public static void setGraffiti(List<BlockPos> positions, int maxTunnels) {
        graffiti = List.copyOf(positions);
        maxTunnelsPerGraffiti = maxTunnels;
    }

    public static java.util.Set<Integer> dreamEntityIds() {
        return dreamEntityIds;
    }

    public static void setDreamEntityIds(List<Integer> ids) {
        dreamEntityIds = java.util.Set.copyOf(ids);
    }

    /** Whether one layer has a dream alloy spear anchored; mirrored from the server. */
    public static boolean isAnchorBound(boolean dreamSide) {
        return dreamSide ? dreamAnchorBound : realAnchorBound;
    }

    public static void setAnchorBound(boolean dreamSide, boolean value) {
        if (dreamSide) {
            dreamAnchorBound = value;
        } else {
            realAnchorBound = value;
        }
    }

    /** UUIDs of the players that are dreaming somewhere else, shown lying down on this client. */
    public static java.util.Set<java.util.UUID> dreamers() {
        return dreamers;
    }

    public static void setDreamers(List<java.util.UUID> ids) {
        dreamers = java.util.Set.copyOf(ids);
    }

    /** {@return whether the player with this UUID is dreaming, as far as this client knows} */
    public static boolean isDreamer(java.util.UUID id) {
        java.util.Set<java.util.UUID> current = dreamers;
        return !current.isEmpty() && current.contains(id);
    }

    /**
     * Drops every piece of dream state.
     *
     * <p>All of it is session state that arrives from the server, so a client that keeps it across a
     * disconnect starts the next world believing whatever the previous one said - a stale "dreaming"
     * flag would apply an old patch set to the new world before the server ever speaks.</p>
     */
    public static void reset() {
        DreamClientBlockData.reset();
        DreamTransition.reset();
        dreaming = false;
        dreamStateKnown = false;
        realAnchorBound = false;
        dreamAnchorBound = false;
        paletteSwapped = false;
        graffiti = List.of();
        maxTunnelsPerGraffiti = 5;
        dreamers = java.util.Set.of();
        dreamEntityIds = java.util.Set.of();
    }
}
