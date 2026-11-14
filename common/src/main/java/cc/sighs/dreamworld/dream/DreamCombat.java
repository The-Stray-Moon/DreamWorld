package cc.sighs.dreamworld.dream;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class DreamCombat {
    private static final Map<UUID, Boolean> CRITICAL_ATTACKS = new HashMap<>();

    private DreamCombat() {
    }

    public static void updateMovement(ServerPlayer player, double nextY, boolean onGround) {
        double drop = player.getY() - nextY;
        if (onGround || player.isPassenger() || player.isInWater() || player.onClimbable()
                || player.getAbilities().flying) {
            player.fallDistance = 0;
        } else if (drop > 0) {
            player.fallDistance += (float) drop;
        }
    }

    public static void beginAttack(ServerPlayer player, Entity target) {
        CRITICAL_ATTACKS.put(player.getUUID(), player.getAttackStrengthScale(0.5F) > 0.9F
                && player.fallDistance > 0 && !DreamEntityAccess.onGround(player) && !player.onClimbable()
                && !player.isInWater() && !player.hasEffect(MobEffects.BLINDNESS)
                && !player.isPassenger() && !player.isSprinting() && target instanceof LivingEntity);
    }

    public static void endAttack(ServerPlayer player) {
        CRITICAL_ATTACKS.remove(player.getUUID());
    }

    public static void intrusionFeedback(ServerPlayer player, ServerLevel level, Entity target) {
        if (!Boolean.TRUE.equals(CRITICAL_ATTACKS.get(player.getUUID()))) {
            return;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1, 1);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                target.getZ(), 16, target.getBbWidth() * 0.5, target.getBbHeight() * 0.5,
                target.getBbWidth() * 0.5, 0.1);
    }
}
