package cc.sighs.dreamworld.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DreamPlaneTest {
    @Test
    void enteringStartsBehindAndEndsAhead() {
        DreamPlane plane = new DreamPlane(10.0D, 64.0D, 20.0D, 0.0F, 100.0F, 4.0F, true);

        assertEquals(104.0F, plane.half(), 1.0E-6F);
        assertEquals(0.0F, plane.normalX(), 1.0E-6F);
        assertEquals(1.0F, plane.normalZ(), 1.0E-6F);
        // Halfway across the travel is exactly the player.
        assertEquals(10.0D, plane.pointX(0.5F), 1.0E-6D);
        assertEquals(20.0D, plane.pointZ(0.5F), 1.0E-6D);
        // One range behind and one range ahead.
        assertEquals(-84.0D, plane.pointZ(0.0F), 1.0E-6D);
        assertEquals(124.0D, plane.pointZ(1.0F), 1.0E-6D);
        assertEquals(64.0D, plane.pointY(), 1.0E-6D);
    }

    @Test
    void wakingRunsTheSamePathBackwards() {
        DreamPlane plane = new DreamPlane(10.0D, 64.0D, 20.0D, 0.0F, 100.0F, 4.0F, false);

        assertEquals(0.0F, plane.normalX(), 1.0E-6F);
        assertEquals(-1.0F, plane.normalZ(), 1.0E-6F);
        assertEquals(124.0D, plane.pointZ(0.0F), 1.0E-6D);
        assertEquals(20.0D, plane.pointZ(0.5F), 1.0E-6D);
        assertEquals(-84.0D, plane.pointZ(1.0F), 1.0E-6D);
    }

    @Test
    void theYawTurnsTheSweepAxis() {
        // Yaw 90 faces west (-X), so the travel is along X and Z stays at the player.
        DreamPlane plane = new DreamPlane(10.0D, 64.0D, 20.0D, 90.0F, 100.0F, 4.0F, true);

        assertEquals(-1.0F, plane.normalX(), 1.0E-6F);
        assertEquals(0.0F, plane.normalZ(), 1.0E-6F);
        assertEquals(114.0D, plane.pointX(0.0F), 1.0E-6D);
        assertEquals(10.0D, plane.pointX(0.5F), 1.0E-6D);
        assertEquals(-94.0D, plane.pointX(1.0F), 1.0E-6D);
        assertEquals(20.0D, plane.pointZ(0.5F), 1.0E-6D);
    }
}
