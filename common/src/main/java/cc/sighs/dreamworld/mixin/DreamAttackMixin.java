package cc.sighs.dreamworld.mixin;

import cc.sighs.dreamworld.dream.DreamCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class DreamAttackMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void dreamworld$beginAttack(Entity target, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            DreamCombat.beginAttack(player, target);
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void dreamworld$endAttack(Entity target, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            DreamCombat.endAttack(player);
        }
    }
}
