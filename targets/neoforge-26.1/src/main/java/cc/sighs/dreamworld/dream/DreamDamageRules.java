package cc.sighs.dreamworld.dream;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

/**
 * Damage rules of the dream layer.
 *
 * <p>Dream creatures ignore damage except direct dream-alloy sword hits from dreamers. A dreaming player is different: the
 * body stays in the real level, so the dream layer hides it from everything that comes from reality,
 * while damage that originates on the dream side still lands - two dreamers may hurt each other.
 * Holding any dream alloy item anchors the player to reality, so real damage applies again and real
 * creatures can be hit.</p>
 */
public final class DreamDamageRules {
    private DreamDamageRules() {
    }

    /** @return whether the incoming damage must be cancelled */
    public static boolean shouldCancel(Entity entity, @Nullable DamageSource source) {
        if (entity.level().isClientSide()) {
            return false;
        }
        if (DreamEntities.isDreamOnly(entity)) {
            return !(source != null && source.getEntity() instanceof ServerPlayer attacker
                    && source.getDirectEntity() == attacker && DreamManager.isDreaming(attacker)
                    && DreamIntrusion.isHoldingSword(attacker))
                    || entity instanceof cc.sighs.dreamworld.entity.BlubEntity;
        }
        if (entity instanceof ServerPlayer victim && DreamManager.isDreaming(victim)) {
            // Without dream alloy only dream-side damage reaches the dreamer.
            return !DreamWorldRules.holdsDreamAlloy(victim) && !isDreamDamage(source);
        }
        // A dreaming attacker without dream alloy cannot reach real creatures either.
        if (source != null && source.getEntity() instanceof ServerPlayer attacker
                && DreamManager.isDreaming(attacker)
                && !DreamWorldRules.holdsDreamAlloy(attacker)
                && !isDreamTarget(entity)) {
            return true;
        }
        return false;
    }

    /** @return whether the damage originates on the dream side */
    private static boolean isDreamDamage(@Nullable DamageSource source) {
        if (source == null) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer player) {
            return DreamManager.isDreaming(player);
        }
        return attacker != null && DreamEntities.isDreamOnly(attacker);
    }

    /** @return whether the victim belongs to the dream side */
    private static boolean isDreamTarget(Entity entity) {
        if (entity instanceof ServerPlayer player) {
            return DreamManager.isDreaming(player);
        }
        return DreamEntities.isDreamOnly(entity);
    }
}
