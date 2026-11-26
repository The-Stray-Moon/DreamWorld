package cc.sighs.dreamworld.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DreamTransitionTest {
    private final AtomicInteger rebuilds = new AtomicInteger();

    @BeforeEach
    void resetTransition() {
        DreamTransition.reset();
        rebuilds.set(0);
        DreamTransition.installRenderer(() -> true, rebuilds::incrementAndGet);
        DreamTransition.installSound(() -> { });
    }

    @Test
    void planeProgressReachesTheEndOfTheSweep() {
        assertEquals(0.0F, DreamTransition.planeProgress(0.0F), 1.0E-6F);
        assertEquals(1.0F, DreamTransition.planeProgress(DreamTransition.SWEEP_END), 1.0E-6F);
        assertEquals(1.0F, DreamTransition.planeProgress(1.0F), 1.0E-6F);

        float previous = -1.0F;
        for (float progress = 0.0F; progress <= 1.0F; progress += 0.01F) {
            float value = DreamTransition.planeProgress(progress);
            assertTrue(value >= previous - 1.0E-6F, "the plane must not travel backwards");
            previous = value;
        }
    }

    @Test
    void planeEaseIsFastSlowFast() {
        assertEquals(0.0F, DreamTransition.planeEase(0.0F), 1.0E-6F);
        assertEquals(1.0F, DreamTransition.planeEase(1.0F), 1.0E-6F);
        // The zones are 25% / 50% / 75% of the time; the player is crossed exactly at 50%.
        assertEquals(0.35F, DreamTransition.planeEase(0.25F), 1.0E-5F);
        assertEquals(0.5F, DreamTransition.planeEase(0.5F), 1.0E-5F);
        assertEquals(0.65F, DreamTransition.planeEase(0.75F), 1.0E-5F);

        float early = DreamTransition.planeEase(0.25F) - DreamTransition.planeEase(0.0F);
        float middle = DreamTransition.planeEase(0.75F) - DreamTransition.planeEase(0.25F);
        float late = DreamTransition.planeEase(1.0F) - DreamTransition.planeEase(0.75F);
        assertTrue(early > middle, "the opening must outrun the slow middle");
        assertTrue(late > middle, "the closing must outrun the slow middle");
        assertEquals(early, late, 1.0E-5F);

        float previous = -1.0F;
        for (float time = 0.0F; time <= 1.0F; time += 0.01F) {
            float value = DreamTransition.planeEase(time);
            assertTrue(value >= previous - 1.0E-6F, "the eased travel must stay monotonic");
            previous = value;
        }
    }

    @Test
    void simulationHoldsThenFadesOut() {
        assertEquals(1.0F, DreamTransition.simulation(0.0F), 1.0E-6F);
        assertEquals(1.0F, DreamTransition.simulation(DreamTransition.SWEEP_END), 1.0E-6F);
        assertEquals(0.0F, DreamTransition.simulation(1.0F), 1.0E-6F);

        float previous = 2.0F;
        for (float progress = DreamTransition.SWEEP_END; progress <= 1.0F; progress += 0.001F) {
            float value = DreamTransition.simulation(progress);
            assertTrue(value <= previous + 1.0E-6F, "the simulation must only fade out");
            previous = value;
        }
        assertEquals(1.0F, DreamTransition.glow(0.3F), 1.0E-6F);
        assertEquals(0.0F, DreamTransition.glow(1.0F), 1.0E-6F);
    }

    @Test
    void enteringKeepsRealityUntilThePlaneHasCrossed() {
        assertTrue(DreamTransition.begin(true, true));
        assertFalse(DreamTransition.visualDreaming());
        assertTrue(DreamTransition.visualPaletteSwapped(),
                "the cover must use the palette of the dream being entered");

        int ticksToSwap = (int) Math.ceil(DreamTransition.SWEEP_END * DreamTransition.DURATION_TICKS);
        for (int tick = 0; tick < ticksToSwap; tick++) {
            DreamTransition.tick();
        }
        assertTrue(DreamTransition.visualDreaming(), "the layer must flip only after the plane crossed");
        assertEquals(1, rebuilds.get(), "the flip must rebuild the chunk meshes exactly once");

        while (DreamTransition.active()) {
            DreamTransition.tick();
        }
        assertEquals(1, rebuilds.get());
        assertFalse(DreamTransition.visualDreaming());
    }

    @Test
    void leavingKeepsTheDreamPaletteUntilThePlaneHasCrossed() {
        assertTrue(DreamTransition.begin(false, true));
        assertFalse(DreamTransition.visualDreaming(), "the underlying world is reality during the sweep");
        assertTrue(DreamTransition.visualPaletteSwapped(),
                "waking must keep the palette of the dream it covers");

        while (DreamTransition.active()) {
            DreamTransition.tick();
        }
        assertFalse(DreamTransition.visualDreaming());
        assertEquals(0, rebuilds.get(), "waking never needs to flip the baked palette");
    }

    @Test
    void theSoundFiresOncePerStartedSweep() {
        AtomicInteger sounds = new AtomicInteger();
        DreamTransition.installSound(sounds::incrementAndGet);

        assertTrue(DreamTransition.begin(true, false));
        assertEquals(1, sounds.get());

        assertTrue(DreamTransition.begin(false, false));
        assertEquals(2, sounds.get());
    }

    @Test
    void withoutRendererTheCallerUsesTheFallback() {
        DreamTransition.installRenderer(() -> false, () -> { });

        assertFalse(DreamTransition.begin(true, false));
        assertFalse(DreamTransition.active());
        assertEquals(1.0F, DreamTransition.progress(0.5F), 1.0E-6F);
    }
}
