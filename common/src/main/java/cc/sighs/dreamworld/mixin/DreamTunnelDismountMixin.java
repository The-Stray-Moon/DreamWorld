package cc.sighs.dreamworld.mixin;

import cc.sighs.dreamworld.boat.DreamTunnelBoat;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class DreamTunnelDismountMixin {
    @Inject(method = "stopRiding", at = @At("HEAD"), cancellable = true)
    private void dreamworld$dismountInPlace(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        Entity vehicle = self.getVehicle();
        if (!(self instanceof Player) || !(vehicle instanceof DreamTunnelBoat tunnelBoat)
                || !tunnelBoat.inDreamTunnel()) {
            return;
        }
        Vec3 position = self.position();
        self.removeVehicle();
        if (self.getVehicle() != vehicle) {
            tunnelBoat.detachDreamTunnel();
            self.setPos(position.x, position.y, position.z);
            self.dismountTo(position.x, position.y, position.z);
            self.setDeltaMovement(Vec3.ZERO);
            self.fallDistance = 0.0F;
        }
        ci.cancel();
    }
}
