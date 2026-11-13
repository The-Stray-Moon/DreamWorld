package cc.sighs.dreamworld.dream;

import cc.sighs.dreamworld.entity.BlubEntity;
import cc.sighs.dreamworld.entity.BlubState;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Keeps tamed Blubs on the same layer as their owner.
 *
 * <p>A dream is a client-side view of the same server level, so crossing the mirror does not change
 * the pet's level. What changes is which client may receive it: a dream Blub is only sent to
 * dreaming players, a real one to everybody. The owner's dream state is therefore copied onto every
 * pet each cleanup tick, which is also what brings a pet back out of the dream when its owner wakes
 * or logs out.</p>
 */
public final class BlubCompanions {
    private BlubCompanions() {
    }

    /**
     * Moves every pet of one owner to the owner's layer immediately.
     *
     * <p>Called on a dream-state change so the pet does not stay hidden for a polling interval.
     * Tracking is refreshed for every player because the pet becomes real for the awake players as
     * well, not just for its owner.</p>
     */
    public static void syncOwnerLayer(ServerLevel level, ServerPlayer player, boolean dreaming) {
        boolean changed = false;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof BlubEntity blub) || !blub.isTamed()
                    || !player.getUUID().equals(blub.getOwnerId())) {
                continue;
            }
            if (blub.isDreamOnly() == dreaming && DreamEntities.isDreamOnly(blub) == dreaming) {
                continue;
            }
            blub.setDreamOnly(dreaming);
            DreamEntities.setDreamOnly(blub, dreaming);
            changed = true;
        }
        if (changed) {
            refreshTracking(level);
        }
    }

    /**
     * Reconciles every tamed Blub of the level with its owner's layer.
     *
     * <p>Tracked blubs are sent, removed or re-sent here. Tracking is re-evaluated for every player
     * because a pet becoming real must also reach the other awake players, not just its owner.</p>
     */
    public static void syncLayers(ServerLevel level) {
        boolean changed = false;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof BlubEntity blub) || !blub.isTamed()) {
                continue;
            }
            UUID ownerId = blub.getOwnerId();
            if (ownerId == null) {
                continue;
            }
            Player owner = level.getPlayerByUUID(ownerId);
            boolean dreaming = owner instanceof ServerPlayer serverPlayer
                    && DreamManager.isDreaming(serverPlayer);
            if (blub.isDreamOnly() == dreaming && DreamEntities.isDreamOnly(blub) == dreaming) {
                continue;
            }
            blub.setDreamOnly(dreaming);
            DreamEntities.setDreamOnly(blub, dreaming);
            changed = true;
            if (owner != null) {
                teleportNear(blub, owner);
            }
        }
        if (changed) {
            refreshTracking(level);
        }
    }

    /**
     * Brings every pet of the player next to them.
     *
     * <p>Called after the player's own position is final, so a pet told to stay or patrol still
     * crosses the mirror with its owner instead of being left behind.</p>
     */
    public static void teleportOwnedToOwner(ServerLevel level, ServerPlayer player) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof BlubEntity blub && blub.isTamed()
                    && player.getUUID().equals(blub.getOwnerId())) {
                teleportNear(blub, player);
                // A patrol area belongs to the layer the pet is on; crossing the mirror moves it
                // to the arrival spot instead of leaving it behind on the old coordinates.
                if (blub.getState() == BlubState.PATROL) {
                    blub.setState(BlubState.PATROL);
                }
            }
        }
    }

    /**
     * Lets the nearest following blub of the player swallow a sleeping creature.
     *
     * <p>The blub has to be tamed by the same player, adult, empty and on the same layer as the
     * creature; the creature has to be within reach of that blub. The first blub that accepts is
     * used, so a closer one that is already carrying something does not block a farther one.</p>
     */
    public static boolean swallowWithFollowingBlub(ServerLevel level, Player player,
            net.minecraft.world.entity.LivingEntity target) {
        if (!(target instanceof Mob mob)) {
            return false;
        }
        BlubEntity best = null;
        double bestDistance = 8.0D * 8.0D;
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof BlubEntity blub) || blub == mob || !blub.isTamed()
                    || !player.getUUID().equals(blub.getOwnerId())
                    || blub.getState() != BlubState.FOLLOW
                    || blub.hasStoredMob() || blub.isBaby()
                    || DreamEntities.isDreamOnly(blub) != DreamEntities.isDreamOnly(mob)) {
                continue;
            }
            double distance = blub.distanceToSqr(mob);
            if (distance <= bestDistance) {
                best = blub;
                bestDistance = distance;
            }
        }
        return best != null && best.swallow(mob);
    }

    private static void refreshTracking(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            DreamMobs.refreshTracking(player);
        }
        DreamEntities.syncAll(level);
    }

    /**
     * Moves a pet next to {@code target}, picking a spot that is not inside terrain when possible.
     *
     * <p>No safe spot within two blocks falls back to the target's own position; overlapping is
     * recoverable, being teleported into a wall is not.</p>
     */
    public static void teleportNear(BlubEntity pet, Entity target) {
        Level level = pet.getWorld();
        BlockPos base = target.blockPosition();
        for (int attempt = 0; attempt < 12; attempt++) {
            int dx = pet.getRandom().nextInt(5) - 2;
            int dz = pet.getRandom().nextInt(5) - 2;
            BlockPos candidate = base.offset(dx, 0, dz);
            if (isFree(level, candidate)) {
                pet.teleportTo(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D);
                return;
            }
        }
        pet.teleportTo(target.getX(), target.getY(), target.getZ());
    }

    private static boolean isFree(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }
}
