package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.BlubTint;
import cc.sighs.dreamworld.entity.BlubEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tints a Blub's model with its dye colour. The model texture is neutral, so the existing per-vertex
 * shading is multiplied by the tint and survives.
 *
 * <p>The entity being rendered is put in a thread-local at the head of the render call: the
 * single-argument {@code @ModifyArg} form is the one Mixin can bind reliably here, so the entity
 * cannot be passed to the colour handlers directly.</p>
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererTintMixin {
    private static final String RENDER =
            "render(Lnet/minecraft/world/entity/LivingEntity;FF"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
    private static final String RENDER_TO_BUFFER =
            "Lnet/minecraft/client/model/EntityModel;renderToBuffer("
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V";
    private static final ThreadLocal<LivingEntity> CURRENT = new ThreadLocal<>();

    @Inject(method = RENDER, at = @At("HEAD"))
    private void dreamworld$begin(LivingEntity entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        CURRENT.set(entity);
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void dreamworld$end(LivingEntity entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        CURRENT.remove();
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 4)
    private float dreamworld$tintRed(float red) {
        LivingEntity entity = CURRENT.get();
        return entity instanceof BlubEntity blub
                ? red * BlubTint.floats(blub.getColor())[0] : red;
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 5)
    private float dreamworld$tintGreen(float green) {
        LivingEntity entity = CURRENT.get();
        return entity instanceof BlubEntity blub
                ? green * BlubTint.floats(blub.getColor())[1] : green;
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 6)
    private float dreamworld$tintBlue(float blue) {
        LivingEntity entity = CURRENT.get();
        return entity instanceof BlubEntity blub
                ? blue * BlubTint.floats(blub.getColor())[2] : blue;
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 7)
    private float dreamworld$tintAlpha(float alpha) {
        LivingEntity entity = CURRENT.get();
        return entity instanceof BlubEntity blub && blub.hasStoredMob()
                ? Math.min(alpha, 0.6F) : alpha;
    }
}
