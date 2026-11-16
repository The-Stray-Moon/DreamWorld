package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.DreamTerrainTint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumBlockTintMixin {
    @ModifyArg(method = "bufferQuad", at = @At(value = "INVOKE",
            target = "Lnet/caffeinemc/mods/sodium/api/util/ColorARGB;toABGR(I)I"), index = 0)
    private int dreamworld$tint(int color) {
        SodiumBlockContextAccess context = (SodiumBlockContextAccess) this;
        return DreamTerrainTint.block(color, context.dreamworld$state(), context.dreamworld$pos());
    }
}
