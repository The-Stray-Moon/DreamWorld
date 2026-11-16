package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.DreamTerrainTint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumLegacyBlockTintMixin {
    @Inject(method = "getVertexColors", at = @At("RETURN"))
    private void dreamworld$tint(@Coerce Object context, @Coerce Object provider, @Coerce Object quad,
            CallbackInfoReturnable<int[]> cir) {
        SodiumLegacyBlockContextAccess block = (SodiumLegacyBlockContextAccess) context;
        int[] colors = cir.getReturnValue();
        for (int i = 0; i < colors.length; i++) {
            int argb = DreamTerrainTint.swapRedBlue(colors[i]);
            colors[i] = DreamTerrainTint.swapRedBlue(
                    DreamTerrainTint.block(argb, block.dreamworld$state(), block.dreamworld$pos()));
        }
    }
}
