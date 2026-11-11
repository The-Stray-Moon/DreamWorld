package cc.sighs.dreamworld.entity;

import cc.sighs.dreamworld.dream.BlubCompanions;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/**
 * Keeps a tamed Blub near its owner while the order is {@link BlubState#FOLLOW}.
 *
 * <p>An owner who enters or leaves the dream layer is teleported across the mirror, which can be
 * far more than a path can cover. The Blub therefore teleports after the owner beyond
 * {@link #TELEPORT_DISTANCE_SQR}; closer than that it simply walks.</p>
 */
public class BlubFollowOwnerGoal extends Goal {
    /** Distance at which the Blub starts walking towards its owner. */
    private static final double START_DISTANCE_SQR = 2.5D * 2.5D;
    /** Distance at which the Blub has arrived and may wander around the owner. */
    private static final double STOP_DISTANCE_SQR = 2.0D * 2.0D;
    /** Distance beyond which walking is replaced by a teleport. */
    private static final double TELEPORT_DISTANCE_SQR = 12.0D * 12.0D;
    /** Ticks between two path recalculations while the owner keeps moving. */
    private static final int REPATH_INTERVAL = 10;
    private static final double SPEED = 1.1D;

    private final BlubEntity blub;
    @Nullable
    private Player owner;
    private int repathTicks;

    public BlubFollowOwnerGoal(BlubEntity blub) {
        this.blub = blub;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!blub.isTamed() || blub.getState() != BlubState.FOLLOW) {
            return false;
        }
        Player candidate = blub.getOwner();
        if (candidate == null || !candidate.isAlive() || candidate.isSpectator()
                || !blub.isInSameLevelAs(candidate)) {
            return false;
        }
        if (blub.distanceToSqr(candidate) < START_DISTANCE_SQR) {
            return false;
        }
        this.owner = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return blub.isTamed()
                && blub.getState() == BlubState.FOLLOW
                && owner != null
                && owner.isAlive()
                && !owner.isSpectator()
                && blub.isInSameLevelAs(owner)
                && blub.distanceToSqr(owner) > STOP_DISTANCE_SQR;
    }

    @Override
    public void start() {
        this.repathTicks = 0;
    }

    @Override
    public void stop() {
        this.owner = null;
        blub.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (owner == null) {
            return;
        }
        if (blub.distanceToSqr(owner) > TELEPORT_DISTANCE_SQR) {
            BlubCompanions.teleportNear(blub, owner);
            this.repathTicks = 0;
            return;
        }
        if (--this.repathTicks <= 0) {
            this.repathTicks = REPATH_INTERVAL;
            blub.getNavigation().moveTo(owner.getX(), owner.getY(), owner.getZ(), SPEED);
        }
    }
}
