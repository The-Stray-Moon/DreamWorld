package cc.sighs.dreamworld.client;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.world.phys.Vec3;

public final class DreamBoatWake {
    private final Map<Object, Vec3> positions = new WeakHashMap<>();

    public static boolean isDreamingRider(UUID rider, UUID localPlayer) {
        return rider.equals(localPlayer) ? DreamClientState.isDreaming() : DreamClientState.isDreamer(rider);
    }

    public Vec3 motion(Object boat, Vec3 position, Vec3 velocity, boolean locallyDriven) {
        Vec3 previous = positions.put(boat, position);
        if (locallyDriven) {
            return velocity;
        }
        Vec3 motion = previous == null ? Vec3.ZERO : position.subtract(previous);
        return motion.lengthSqr() > 64.0D ? Vec3.ZERO : motion;
    }
}
