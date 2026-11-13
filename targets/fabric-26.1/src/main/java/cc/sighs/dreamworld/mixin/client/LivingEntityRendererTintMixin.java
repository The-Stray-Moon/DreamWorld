package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.BlubTint;
import cc.sighs.dreamworld.client.entity.BlubRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tints a Blub's model with its dye colour through the renderer's model tint, which 26.1 applies to
 * every submitted body. The model texture is neutral, so the per-vertex shading survives.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererTintMixin {
    @Inject(method = "getModelTint", at = @At("HEAD"), cancellable = true)
    private void dreamworld$tintBlub(LivingEntityRenderState state,
            CallbackInfoReturnable<Integer> cir) {
        if (state instanceof BlubRenderState blub) {
            cir.setReturnValue(BlubTint.argb(DyeColor.byId(blub.colorId), blub.storing));
        }
    }
}
