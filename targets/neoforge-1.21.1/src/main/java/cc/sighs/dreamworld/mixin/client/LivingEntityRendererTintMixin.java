package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.BlubTint;
import cc.sighs.dreamworld.entity.BlubEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Tints a Blub's model with its dye colour. The model texture is neutral, so the existing per-vertex
 * shading is multiplied by the tint and survives.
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

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 4)
    private int dreamworld$tintColor(int color, LivingEntity entity, float yaw, float partialTick,
            PoseStack pose, MultiBufferSource buffers, int light) {
        return entity instanceof BlubEntity blub
                ? BlubTint.multiplyArgb(color, blub.getColor()) : color;
    }
}
