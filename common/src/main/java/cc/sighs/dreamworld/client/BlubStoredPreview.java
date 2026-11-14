package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.entity.BlubEntity;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;

public final class BlubStoredPreview {
    private static final Map<BlubEntity, Cached> CACHE = new WeakHashMap<>();
    private static final Set<Entity> PREVIEWS = Collections.newSetFromMap(new WeakHashMap<>());

    private record Cached(CompoundTag data, Entity entity) {
    }

    private BlubStoredPreview() {
    }

    public static boolean isPreview(Entity entity) {
        return PREVIEWS.contains(entity);
    }

    public static Entity get(BlubEntity blub) {
        CompoundTag data = blub.getStoredMobRenderData();
        if (!blub.hasStoredMob() || data.isEmpty()) {
            CACHE.remove(blub);
            return null;
        }
        Cached cached = CACHE.get(blub);
        if (cached != null && cached.data().equals(data)) {
            return cached.entity();
        }
        Entity entity = BlubStoredPreviewAccess.create(blub, data);
        if (entity != null) {
            entity.setInvisible(false);
            entity.setSilent(true);
            entity.setCustomNameVisible(false);
            if (entity instanceof LivingEntity living) {
                living.stopSleeping();
                living.setPose(Pose.STANDING);
            }
            if (entity instanceof Mob mob) {
                mob.setNoAi(true);
            }
            PREVIEWS.add(entity);
        }
        CACHE.put(blub, new Cached(data, entity));
        return entity;
    }

    public static Entity prepare(BlubEntity blub, float partialTick) {
        Entity entity = get(blub);
        if (entity == null) {
            return null;
        }
        float yaw = net.minecraft.util.Mth.rotLerp(partialTick, blub.yBodyRotO, blub.yBodyRot);
        entity.setPos(blub.getX(), blub.getY(), blub.getZ());
        entity.xo = entity.getX();
        entity.yo = entity.getY();
        entity.zo = entity.getZ();
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        entity.setXRot(0);
        entity.xRotO = 0;
        entity.tickCount = blub.tickCount;
        entity.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        entity.setTicksFrozen(0);
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = yaw;
            living.yBodyRotO = yaw;
            living.yHeadRot = yaw;
            living.yHeadRotO = yaw;
            living.hurtTime = 0;
            living.deathTime = 0;
        }
        return entity;
    }

    public static float fitScale(Entity entity, float bodyScale) {
        return Math.min(0.5F * bodyScale / Math.max(0.1F, entity.getBbWidth()),
                0.34F * bodyScale / Math.max(0.1F, entity.getBbHeight()));
    }
}
