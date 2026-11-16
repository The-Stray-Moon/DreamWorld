package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.DreamTerrainTint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.embeddedt.embeddium.impl.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class EmbeddiumBlockTintMixin {
    @Inject(method = "getVertexColors", at = @At("RETURN"))
    private void dreamworld$tint(@Coerce Object context, @Coerce Object provider, @Coerce Object quad,
            CallbackInfoReturnable<int[]> cir) {
        EmbeddiumBlockContextAccess block = (EmbeddiumBlockContextAccess) context;
        int[] colors = cir.getReturnValue();
        for (int i = 0; i < colors.length; i++) {
            int argb = DreamTerrainTint.swapRedBlue(colors[i]);
            colors[i] = DreamTerrainTint.swapRedBlue(
                    DreamTerrainTint.block(argb, block.dreamworld$state(), block.dreamworld$pos()));
        }
    }
}
