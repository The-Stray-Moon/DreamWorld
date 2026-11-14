package cc.sighs.dreamworld.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;

/**
 * Starry wake behind a boat driven through the dream layer.
 *
 * <p>A dream boat may slide over any block at blue-ice speed, so its wake is the only cue of how fast
 * it is going. The trail is made of the glow squid's own sparkle particle - the small green twinkling
 * stars that hover around the squid - which fits the pale, lit dream palette. It is emitted behind the
 * hull, a faster boat meaning a denser trail.</p>
 *
 * <p>Each observer draws nearby dream boats, using synced dreamer identities and position changes
 * for remote boats whose network velocity is zero.</p>
 */
public final class DreamBoatTrail {
    /** Horizontal speed below which the boat is considered parked and leaves no wake. */
    private static final double MIN_SPEED_SQR = 0.004D;
    /** Distance behind the hull centre the sparks are released at. */
    private static final double TRAIL_OFFSET = 0.7D;
    /** Hard cap per tick, so a tunnel-speed run cannot flood the particle engine. */
    private static final int MAX_PARTICLES_PER_TICK = 6;

    private DreamBoatTrail() {
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || minecraft.isPaused()) {
            return;
        }
        for (var rider : level.players()) {
            if (!(rider.getVehicle() instanceof AbstractBoat boat) || boat.getControllingPassenger() != rider) {
                continue;
            }
            Vec3 motion = WAKE.motion(boat, boat.position(), boat.getDeltaMovement(), rider == player);
            if (!DreamBoatWake.isDreamingRider(rider.getUUID(), player.getUUID())
                    || player.distanceToSqr(boat) > 128.0D * 128.0D) {
                continue;
            }
            emit(level, boat, motion);
        }
    }

    private static final DreamBoatWake WAKE = new DreamBoatWake();

    private static void emit(ClientLevel level, AbstractBoat boat, Vec3 motion) {
        double speedSqr = motion.x * motion.x + motion.z * motion.z;
        if (speedSqr < MIN_SPEED_SQR) {
            return;
        }
        Vec3 direction = new Vec3(motion.x, 0.0D, motion.z).normalize();
        Vec3 centre = boat.position().add(direction.scale(-TRAIL_OFFSET)).add(0.0D, 0.1D, 0.0D);
        Vec3 side = new Vec3(-direction.z, 0.0D, direction.x);
        // Wider boats trail a little across the hull, so the wake does not read as a single thread.
        double halfWidth = boat.getBbWidth() * 0.35D;
        int count = Mth.clamp((int) Math.ceil(speedSqr * 30.0D), 1, MAX_PARTICLES_PER_TICK);
        for (int index = 0; index < count; index++) {
            double spread = (level.getRandom().nextDouble() - 0.5D) * 2.0D * halfWidth;
            Vec3 point = centre.add(side.scale(spread));
            // The glow sparkle drifts on its own; a faint backward nudge keeps the trail behind the
            // boat instead of hanging over it.
            level.addParticle(ParticleTypes.GLOW, point.x, point.y, point.z,
                    -motion.x * 0.05D, 0.01D, -motion.z * 0.05D);
        }
    }
}
