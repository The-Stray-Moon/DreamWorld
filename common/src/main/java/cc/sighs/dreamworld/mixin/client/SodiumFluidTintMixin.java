package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.DreamTerrainTint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public abstract class SodiumFluidTintMixin {
    @Shadow @Final private int[] quadColors;

    @Inject(method = "updateQuad", at = @At("RETURN"))
    private void dreamworld$tint(@Coerce Object quad, @Coerce Object level, BlockPos pos,
            @Coerce Object lighter, Direction direction, @Coerce Object facing, float brightness,
            @Coerce Object provider, FluidState state, CallbackInfo ci) {
        if (!state.is(FluidTags.WATER)) {
            return;
        }
        for (int i = 0; i < this.quadColors.length; i++) {
            int argb = DreamTerrainTint.swapRedBlue(this.quadColors[i]);
            this.quadColors[i] = DreamTerrainTint.swapRedBlue(DreamTerrainTint.water(argb, pos));
        }
    }
}
