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
 * cannot be passed to the colour handler directly.</p>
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
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V";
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
    private int dreamworld$tintColor(int color) {
        LivingEntity entity = CURRENT.get();
        return entity instanceof BlubEntity blub
                ? BlubTint.multiplyArgb(color, blub.getColor(), blub.hasStoredMob()) : color;
    }
}
