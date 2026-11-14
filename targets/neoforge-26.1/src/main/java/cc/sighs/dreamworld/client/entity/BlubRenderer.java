package cc.sighs.dreamworld.client.entity;

import cc.sighs.dreamworld.DreamWorld;
import cc.sighs.dreamworld.entity.BlubEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Renderer of the Blub: the custom blocky model with its original texture. Non-default dye colours
 * use a runtime hue-rotated texture; 26.1 carries the dye through {@link BlubRenderState}.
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
        BlubContentsRenderer.extract(blub, state, partialTicks);
        state.resting = blub.isDown();
        state.tamed = blub.isTamed();
        state.following = blub.getState() == cc.sighs.dreamworld.entity.BlubState.FOLLOW;
        state.storing = blub.hasStoredMob();
        state.tickCount = blub.tickCount;
        state.colorId = blub.getColor().getId();
        state.clips = this.clips.computeIfAbsent(blub, ignored -> new BlubAnimationClips());
    }

    @Override
    public void submit(BlubRenderState state, com.mojang.blaze3d.vertex.PoseStack pose,
            net.minecraft.client.renderer.SubmitNodeCollector collector,
            net.minecraft.client.renderer.state.level.CameraRenderState camera) {
        BlubContentsRenderer.submit(state, pose, collector, camera);
        super.submit(state, pose, collector, camera);
    }

    @Override
    protected RenderType getRenderType(BlubRenderState state, boolean bodyVisible,
            boolean translucent, boolean glowing) {
        if (!state.storing) {
            return super.getRenderType(state, bodyVisible, translucent, glowing);
        }
        return glowing ? RenderTypes.outline(getTextureLocation(state))
                : RenderTypes.entityTranslucent(getTextureLocation(state));
    }

    @Override
    public Identifier getTextureLocation(BlubRenderState state) {
        return cc.sighs.dreamworld.client.BlubHueTexture.location(
                net.minecraft.world.item.DyeColor.byId(state.colorId), TEXTURE);
    }
}
