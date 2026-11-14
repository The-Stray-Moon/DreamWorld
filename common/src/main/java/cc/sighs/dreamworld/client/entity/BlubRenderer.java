package cc.sighs.dreamworld.client.entity;

import cc.sighs.dreamworld.DreamWorld;
import cc.sighs.dreamworld.entity.BlubEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renderer of the Blub: the custom blocky model with its original texture. Non-default dye colours
 * use a runtime hue-rotated texture; a blub carrying a creature is drawn translucent.
 */
public class BlubRenderer extends MobRenderer<BlubEntity, BlubModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(DreamWorld.MOD_ID,
                    "textures/entity/blub.png");

    public BlubRenderer(EntityRendererProvider.Context context) {
        super(context, new BlubModel(context.bakeLayer(BlubModel.LAYER)), 0.3F);
    }

    @Override
    public void render(BlubEntity blub, float yaw, float partialTick,
            com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        BlubContentsRenderer.render(blub, yaw, partialTick, pose, buffers, light);
        super.render(blub, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void scale(BlubEntity blub, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
        float scale = blub.getModelScale() / blub.getScale();
        pose.scale(scale, scale, scale);
    }

    @Override
    protected RenderType getRenderType(BlubEntity blub, boolean bodyVisible, boolean translucent,
            boolean glowing) {
        if (!blub.hasStoredMob()) {
            return super.getRenderType(blub, bodyVisible, translucent, glowing);
        }
        ResourceLocation texture = getTextureLocation(blub);
        if (translucent) {
            return RenderType.itemEntityTranslucentCull(texture);
        }
        if (bodyVisible) {
            return RenderType.entityTranslucent(texture);
        }
        return glowing ? RenderType.outline(texture) : null;
    }

    @Override
    public ResourceLocation getTextureLocation(BlubEntity rabbit) {
        return cc.sighs.dreamworld.client.BlubHueTexture.location(rabbit.getColor(), TEXTURE);
    }
}
