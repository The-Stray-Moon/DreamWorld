package cc.sighs.dreamworld.entity;

import cc.sighs.dreamworld.DWObjects;
import cc.sighs.dreamworld.dream.DreamManager;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

public final class BlubTeaGoal extends Goal {
    private final BlubEntity blub;
    @Nullable
    private Player player;

    public BlubTeaGoal(BlubEntity blub) {
        this.blub = blub;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Nullable
    public static Player findHolder(BlubEntity blub) {
        if (blub.isTamed() && blub.getState() != BlubState.FOLLOW) {
            return null;
        }
        Player nearest = null;
        double distance = 64.0D;
        for (Player player : blub.getWorld().players()) {
            if (!(player instanceof ServerPlayer serverPlayer) || player.isSpectator()
                    || !player.isAlive() || DreamManager.isDreaming(serverPlayer) != blub.isDreamOnly()
                    || (blub.isTamed() && !blub.isOwnedBy(player))) {
                continue;
            }
            if (!player.getMainHandItem().is(DWObjects.DREAM_TEA.get())
                    && !player.getOffhandItem().is(DWObjects.DREAM_TEA.get())) {
                continue;
            }
            double candidate = player.distanceToSqr(blub);
            if (candidate <= distance) {
                distance = candidate;
                nearest = player;
            }
        }
        return nearest;
    }

    @Override
    public boolean canUse() {
        player = findHolder(blub);
        return player != null && !blub.isInLove();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        if (player == null) {
            return;
        }
        blub.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (blub.distanceToSqr(player) < 2.25D) {
            blub.getNavigation().stop();
        } else {
            blub.getNavigation().moveTo(player, 1.1D);
        }
    }

    @Override
    public void stop() {
        player = null;
        blub.getNavigation().stop();
    }
}
