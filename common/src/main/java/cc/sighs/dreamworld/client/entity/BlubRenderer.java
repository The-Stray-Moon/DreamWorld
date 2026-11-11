package cc.sighs.dreamworld.client.entity;

import cc.sighs.dreamworld.DreamWorld;
import cc.sighs.dreamworld.entity.BlubEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renderer of the Blub: the custom blocky model with its neutral base texture. The dye colour is a
 * vertex tint applied by the living-renderer mixin.
 */
public class BlubRenderer extends MobRenderer<BlubEntity, BlubModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(DreamWorld.MOD_ID,
                    "textures/entity/blub.png");

    public BlubRenderer(EntityRendererProvider.Context context) {
        super(context, new BlubModel(context.bakeLayer(BlubModel.LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(BlubEntity rabbit) {
        return TEXTURE;
    }
}
