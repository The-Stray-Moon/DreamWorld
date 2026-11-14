package cc.sighs.dreamworld.client.entity;

import cc.sighs.dreamworld.client.BlubStoredPreview;
import cc.sighs.dreamworld.entity.BlubEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public final class BlubContentsRenderer {
    private static boolean extracting;

    private BlubContentsRenderer() {
    }

    public static void extract(BlubEntity blub, BlubRenderState state, float partialTick) {
        state.contents = null;
        state.bodyScale = blub.getModelScale();
        state.scale = state.bodyScale;
        if (extracting || blub.isInvisible()) {
            return;
        }
        var entity = BlubStoredPreview.prepare(blub, partialTick);
        if (entity == null) {
            return;
        }
        extracting = true;
        try {
            entity.setPos(blub.getX(), blub.getY(), blub.getZ());
            state.contentsScale = BlubStoredPreview.fitScale(entity, state.bodyScale);
            state.contents = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(entity, partialTick);
            state.contents.nameTag = null;
            state.contents.scoreText = null;
            state.contents.shadowPieces.clear();
            state.contents.leashStates = null;
        } finally {
            extracting = false;
        }
    }

    public static void submit(BlubRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.contents == null) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(0, 0.14F * state.bodyScale, 0);
            pose.scale(state.contentsScale, state.contentsScale, state.contentsScale);
            state.contents.lightCoords = state.lightCoords;
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(state.contents)
                    .submit(state.contents, pose, collector, camera);
        } finally {
            pose.popPose();
        }
    }
}
