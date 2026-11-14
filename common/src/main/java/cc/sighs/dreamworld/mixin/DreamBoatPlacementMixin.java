package cc.sighs.dreamworld.mixin;

import cc.sighs.dreamworld.boat.DreamBoatPlacement;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BoatItem.class)
public abstract class DreamBoatPlacementMixin extends net.minecraft.world.item.Item {
    protected DreamBoatPlacementMixin(Properties properties) {
        super(properties);
    }

    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BoatItem;"
            + "getPlayerPOVHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;"
            + "Lnet/minecraft/world/level/ClipContext$Fluid;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult dreamworld$clipDream(Level level, Player player, ClipContext.Fluid fluid) {
        return DreamBoatPlacement.isDreaming(player) ? DreamBoatPlacement.clip(level, player, fluid)
                : getPlayerPOVHitResult(level, player, fluid);
    }

    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;"
            + "addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean dreamworld$markPlacedBoat(Level level, Entity boat,
            Level useLevel, Player player, InteractionHand hand) {
        if (DreamBoatPlacement.isDreaming(player)) {
            cc.sighs.dreamworld.boat.DreamBoatPassengers.markDreamBoat(boat);
        }
        return level.addFreshEntity(boat);
    }

    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;"
            + "noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean dreamworld$placeOnDreamTerrain(Level level, Entity boat, AABB box,
            Level useLevel, Player player, InteractionHand hand) {
        return DreamBoatPlacement.noCollision(level, boat, box, player);
    }
}
