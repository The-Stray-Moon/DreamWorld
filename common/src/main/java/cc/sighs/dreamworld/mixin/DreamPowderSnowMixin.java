package cc.sighs.dreamworld.mixin;

import cc.sighs.dreamworld.boat.DreamBoatPassengers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PowderSnowBlock.class)
public abstract class DreamPowderSnowMixin {
    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void dreamworld$supportBoat(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if (context instanceof EntityCollisionContext entityContext
                && entityContext.getEntity() != null
                && DreamBoatPassengers.isDrivenInDream(entityContext.getEntity())) {
            cir.setReturnValue(Shapes.block());
        }
    }
}
