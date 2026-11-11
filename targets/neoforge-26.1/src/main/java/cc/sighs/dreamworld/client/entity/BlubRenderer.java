package cc.sighs.dreamworld.client.entity;

import cc.sighs.dreamworld.DreamWorld;
import cc.sighs.dreamworld.entity.BlubEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.Identifier;

/**
 * Renderer of the Blub: the custom blocky model with its neutral base texture. The dye colour is a
 * vertex tint applied by the living-renderer mixin; 26.1 carries it through {@link BlubRenderState}.
 */
public class BlubRenderer extends MobRenderer<BlubEntity, BlubRenderState, BlubModel> {
    private final Map<BlubEntity, BlubAnimationClips> clips = new WeakHashMap<>();

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(DreamWorld.MOD_ID, "textures/entity/blub.png");

    public BlubRenderer(EntityRendererProvider.Context context) {
        super(context, new BlubModel(context.bakeLayer(BlubModel.LAYER)), 0.3F);
    }

    @Override
    public BlubRenderState createRenderState() {
        return new BlubRenderState();
    }

    @Override
    public void extractRenderState(BlubEntity blub, BlubRenderState state, float partialTicks) {
        super.extractRenderState(blub, state, partialTicks);
        state.resting = blub.isDown();
        state.tickCount = blub.tickCount;
        state.colorId = blub.getColor().getId();
        state.clips = this.clips.computeIfAbsent(blub, ignored -> new BlubAnimationClips());
    }

    @Override
    public Identifier getTextureLocation(BlubRenderState state) {
        return TEXTURE;
    }
}
