package cc.sighs.dreamworld.client.entity;

import cc.sighs.dreamworld.client.BlubStoredPreview;
import cc.sighs.dreamworld.entity.BlubEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;

public final class BlubContentsRenderer {
    private static boolean rendering;

    private BlubContentsRenderer() {
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void render(BlubEntity blub, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light) {
        if (rendering || blub.isInvisible()) {
            return;
        }
        Entity entity = BlubStoredPreview.prepare(blub, partialTick);
        if (entity == null) {
            return;
        }
        rendering = true;
        pose.pushPose();
        try {
            entity.setPos(blub.getX(), blub.getY(), blub.getZ());
            float bodyScale = blub.getModelScale();
            pose.translate(0, 0.14F * bodyScale, 0);
            float scale = BlubStoredPreview.fitScale(entity, bodyScale);
            pose.scale(scale, scale, scale);
            EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
            renderer.render(entity, yaw, partialTick, pose, buffers, light);
        } finally {
            pose.popPose();
            rendering = false;
        }
    }
}
