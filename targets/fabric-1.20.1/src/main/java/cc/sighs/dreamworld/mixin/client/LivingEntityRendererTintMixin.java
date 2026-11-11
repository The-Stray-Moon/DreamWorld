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
                    + "Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V";

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 4)
    private float dreamworld$tintRed(float red, LivingEntity entity, float yaw, float partialTick,
            PoseStack pose, MultiBufferSource buffers, int light) {
        return entity instanceof BlubEntity blub
                ? red * BlubTint.floats(blub.getColor())[0] : red;
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 5)
    private float dreamworld$tintGreen(float green, LivingEntity entity, float yaw,
            float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        return entity instanceof BlubEntity blub
                ? green * BlubTint.floats(blub.getColor())[1] : green;
    }

    @ModifyArg(method = RENDER, at = @At(value = "INVOKE", target = RENDER_TO_BUFFER), index = 6)
    private float dreamworld$tintBlue(float blue, LivingEntity entity, float yaw, float partialTick,
            PoseStack pose, MultiBufferSource buffers, int light) {
        return entity instanceof BlubEntity blub
                ? blue * BlubTint.floats(blub.getColor())[2] : blue;
    }
}
