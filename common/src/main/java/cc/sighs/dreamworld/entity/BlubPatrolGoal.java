package cc.sighs.dreamworld.entity;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.phys.Vec3;

/**
 * Wanders around the fixed center stored on the Blub while the order is
 * {@link BlubState#PATROL}.
 *
 * <p>The vanilla stroll goal never uses the Blub's own position as its anchor; this one draws every
 * target from the patrol center instead, so a patrolling Blub stays inside its assigned area.</p>
 */
public class BlubPatrolGoal extends WaterAvoidingRandomStrollGoal {
    /** How far from the center a patrol target may be picked. */
    public static final int PATROL_RADIUS = 8;
    private static final double SPEED = 0.6D;

    private final BlubEntity blub;

    public BlubPatrolGoal(BlubEntity blub) {
        super(blub, SPEED);
        this.blub = blub;
    }

    @Override
    public boolean canUse() {
        if (!blub.isTamed() || blub.getState() != BlubState.PATROL || blub.isVehicle()) {
            return false;
        }
        Vec3 target = getPosition();
        if (target == null) {
            return false;
        }
        this.wantedX = target.x;
        this.wantedY = target.y;
        this.wantedZ = target.z;
        return true;
    }

    @Nullable
    @Override
    protected Vec3 getPosition() {
        BlockPos center = blub.getPatrolCenter();
        if (center == null) {
            return super.getPosition();
        }
        int dx = blub.getRandom().nextInt(PATROL_RADIUS * 2 + 1) - PATROL_RADIUS;
        int dz = blub.getRandom().nextInt(PATROL_RADIUS * 2 + 1) - PATROL_RADIUS;
        BlockPos target = center.offset(dx, 0, dz);
        return new Vec3(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D);
    }
}
