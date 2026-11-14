package cc.sighs.dreamworld.client.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class BlubAnimationPlaybackTest {
    @Test
    void allClipsApplyToActualBlubRig() {
        ModelPart root = BlubModel.createBodyLayer().bakeRoot();
        for (var entry : BlubAnimationData.CLIPS.entrySet()) {
            for (float t = 0; t < entry.getValue().length(); t += 0.05F) {
                root.getAllParts().forEach(ModelPart::resetPose);
                BlubAnimationPlayer.applyFrame(root, new BlubAnimationPlayer.Frame(entry.getKey(), t, 1));
                root.getAllParts().forEach(part -> {
                    assertTrue(Float.isFinite(part.x) && Float.isFinite(part.y) && Float.isFinite(part.z));
                    assertTrue(Float.isFinite(part.xRot) && Float.isFinite(part.yRot) && Float.isFinite(part.zRot));
                    assertTrue(part.xScale > 0 && part.yScale > 0 && part.zScale > 0);
                });
            }
        }
    }

    @Test
    void tamingSwitchSelectsNewAnimationsAndRestoresWildScale() {
        ModelPart root = BlubModel.createBodyLayer().bakeRoot();
        var player = new BlubAnimationPlayer();
        Object entity = new Object();
        assertTrue(player.apply(root, entity, true, 0, 0, 0, true, false));
        root.getAllParts().forEach(ModelPart::resetPose);
        assertTrue(player.apply(root, entity, true, 0, 0, 25, true, false));
        assertEquals(0.9F, root.getChild("Body").yScale, 0.0001F);
        root.getAllParts().forEach(ModelPart::resetPose);
        assertFalse(player.apply(root, entity, true, 0, 0, 26, false, false));
        assertEquals(1.0F, root.getChild("Body").yScale);
        assertEquals(22.0F, root.getChild("Body").y);
        assertTrue(player.apply(root, entity, true, 0, 0, 27, true, true));
    }

    @Test
    void portablePlaybackMatchesMinecraftKeyframeEngine() {
        for (var entry : BlubAnimationData.CLIPS.entrySet()) {
            var clip = entry.getValue();
            var builder = net.minecraft.client.animation.AnimationDefinition.Builder.withLength(clip.length());
            if (clip.loop()) {
                builder.looping();
            }
            for (var channel : clip.channels()) {
                var keys = new net.minecraft.client.animation.Keyframe[channel.keys().size()];
                for (int i = 0; i < keys.length; i++) {
                    var key = channel.keys().get(i);
                    var v = key.value();
                    var value = switch (channel.target()) {
                        case POSITION -> net.minecraft.client.animation.KeyframeAnimations.posVec(v.x(), v.y(), v.z());
                        case ROTATION -> net.minecraft.client.animation.KeyframeAnimations.degreeVec(v.x(), v.y(), v.z());
                        case SCALE -> net.minecraft.client.animation.KeyframeAnimations.scaleVec(v.x(), v.y(), v.z());
                    };
                    keys[i] = new net.minecraft.client.animation.Keyframe(key.time(), value, key.smooth()
                            ? net.minecraft.client.animation.AnimationChannel.Interpolations.CATMULLROM
                            : net.minecraft.client.animation.AnimationChannel.Interpolations.LINEAR);
                }
                var target = switch (channel.target()) {
                    case POSITION -> net.minecraft.client.animation.AnimationChannel.Targets.POSITION;
                    case ROTATION -> net.minecraft.client.animation.AnimationChannel.Targets.ROTATION;
                    case SCALE -> net.minecraft.client.animation.AnimationChannel.Targets.SCALE;
                };
                builder.addAnimation(channel.bone(), new net.minecraft.client.animation.AnimationChannel(target, keys));
            }
            var definition = builder.build();
            ModelPart actual = BlubModel.createBodyLayer().bakeRoot();
            ModelPart expected = BlubModel.createBodyLayer().bakeRoot();
            var model = new BlubModel(expected);
            for (long millis = 0; millis < clip.length() * 2000; millis += 17) {
                actual.getAllParts().forEach(ModelPart::resetPose);
                expected.getAllParts().forEach(ModelPart::resetPose);
                BlubAnimationPlayer.applyFrame(actual, new BlubAnimationPlayer.Frame(entry.getKey(), millis / 1000.0F, 0.7F));
                net.minecraft.client.animation.KeyframeAnimations.animate(model, definition, millis, 0.7F, new org.joml.Vector3f());
                for (var channel : clip.channels()) {
                    ModelPart a = actual.getChild(channel.bone());
                    ModelPart e = expected.getChild(channel.bone());
                    assertEquals(e.x, a.x, 0.0001F);
                    assertEquals(e.y, a.y, 0.0001F);
                    assertEquals(e.z, a.z, 0.0001F);
                    assertEquals(e.xRot, a.xRot, 0.0001F);
                    assertEquals(e.yRot, a.yRot, 0.0001F);
                    assertEquals(e.zRot, a.zRot, 0.0001F);
                    assertEquals(e.xScale, a.xScale, 0.0001F);
                    assertEquals(e.yScale, a.yScale, 0.0001F);
                    assertEquals(e.zScale, a.zScale, 0.0001F);
                }
            }
        }
    }

    @Test
    void positionAndRotationMatchExportCoordinateConventions() {
        ModelPart root = BlubModel.createBodyLayer().bakeRoot();
        BlubAnimationPlayer.applyFrame(root, new BlubAnimationPlayer.Frame("down2", 0.25F, 1));
        assertEquals(24.1F, root.getChild("Body").y, 0.0001F);
        assertEquals(-57.0F * (float) Math.PI / 180.0F, root.getChild("Left_Hand").xRot, 0.0001F);
        assertEquals(0.9F, root.getChild("Body").yScale, 0.0001F);
    }
}
