package cc.sighs.dreamworld.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class DreamBoatWakeTest {
    @AfterEach
    void reset() {
        DreamClientState.reset();
    }

    @Test
    void observerDoesNotNeedToBeDreamingOrRiding() {
        UUID observer = UUID.randomUUID();
        UUID rider = UUID.randomUUID();
        DreamClientState.setDreamers(List.of(rider));
        assertTrue(DreamBoatWake.isDreamingRider(rider, observer));
        assertFalse(DreamBoatWake.isDreamingRider(observer, observer));
        assertFalse(DreamBoatWake.isDreamingRider(UUID.randomUUID(), observer));
    }

    @Test
    void remoteBoatUsesPositionChangesWhenNetworkVelocityIsZero() {
        var wake = new DreamBoatWake();
        Object boat = new Object();
        assertEquals(Vec3.ZERO, wake.motion(boat, Vec3.ZERO, Vec3.ZERO, false));
        assertEquals(new Vec3(0.5, 0, 1), wake.motion(boat, new Vec3(0.5, 0, 1), Vec3.ZERO, false));
        assertEquals(Vec3.ZERO, wake.motion(boat, new Vec3(0.5, 0, 1), Vec3.ZERO, false));
    }

    @Test
    void boatsHaveSeparateHistoryAndTeleportDoesNotMakeAWake() {
        var wake = new DreamBoatWake();
        Object first = new Object();
        Object second = new Object();
        wake.motion(first, Vec3.ZERO, Vec3.ZERO, false);
        assertEquals(Vec3.ZERO, wake.motion(second, new Vec3(100, 0, 0), Vec3.ZERO, false));
        assertEquals(Vec3.ZERO, wake.motion(first, new Vec3(100, 0, 0), Vec3.ZERO, false));
        Vec3 velocity = new Vec3(1, 0, 1);
        assertEquals(velocity, wake.motion(first, new Vec3(101, 0, 0), velocity, true));
    }
}
