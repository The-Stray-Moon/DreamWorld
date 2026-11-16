package cc.sighs.dreamworld.client.testmixin;

import cc.sighs.dreamworld.client.DreamTerrainTint;
import cc.sighs.dreamworld.client.SodiumClientRenderSmoke;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DreamTerrainTint.class, remap = false)
public abstract class TerrainTintProbeMixin {
    @Inject(method = "block", at = @At("RETURN"))
    private static void block(int input, BlockState state, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        SodiumClientRenderSmoke.record(false, input, cir.getReturnValue(), pos);
    }

    @Inject(method = "water", at = @At("RETURN"))
    private static void water(int input, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        SodiumClientRenderSmoke.record(true, input, cir.getReturnValue(), pos);
    }
}
