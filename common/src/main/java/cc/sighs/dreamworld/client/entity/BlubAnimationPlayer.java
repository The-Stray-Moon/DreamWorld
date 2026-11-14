package cc.sighs.dreamworld.client.entity;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.geom.ModelPart;

public final class BlubAnimationPlayer {
    private final Map<Object, Timeline> timelines = new WeakHashMap<>();

    public record Frame(String clip, float time, float weight) {
    }

    public static final class Timeline {
        private boolean resting;
        private String transition;
        private float transitionStart;
        private float idleStart;
        private boolean moving;
        private String movementClip;
        private float movementStart;

        public Frame frame(boolean down, float ageInTicks, float limbSwing, float amount, boolean following) {
            float seconds = ageInTicks / 20.0F;
            if (down != resting) {
                resting = down;
                transition = down ? "down" : "down3";
                transitionStart = seconds;
            }
            if (transition != null) {
                float elapsed = Math.max(0.0F, seconds - transitionStart);
                if (elapsed < BlubAnimationData.CLIPS.get(transition).length()) {
                    return new Frame(transition, elapsed, 1.0F);
                }
                transition = null;
                idleStart = seconds;
            }
            if (down) {
                return new Frame("down2", seconds - transitionStart - BlubAnimationData.CLIPS.get("down").length(), 1.0F);
            }
            if (amount > 0.05F) {
                String clip = following ? "scared_run" : "walk";
                if (!moving || !clip.equals(movementClip)) {
                    movementStart = seconds;
                    movementClip = clip;
                }
                moving = true;
                return new Frame(clip, seconds - movementStart, 1.0F);
            }
            if (moving) {
                moving = false;
                idleStart = seconds;
            }
            return new Frame("Idle", seconds - idleStart, 1.0F);
        }
    }

    public boolean apply(ModelPart root, Object entity, boolean resting, float limbSwing, float amount, float age,
            boolean tamed, boolean following) {
        root.getAllParts().forEach(part -> BlubPartScale.set(part, 1.0F, 1.0F, 1.0F));
        if (!tamed) {
            timelines.remove(entity);
            return false;
        }
        Frame frame = timelines.computeIfAbsent(entity, ignored -> new Timeline()).frame(resting, age, limbSwing, amount, following);
        applyFrame(root, frame);
        return true;
    }

    public static void applyFrame(ModelPart root, Frame frame) {
        BlubAnimationData.Clip clip = BlubAnimationData.CLIPS.get(frame.clip());
        float time = clip.time(frame.time());
        for (BlubAnimationData.Channel channel : clip.channels()) {
            ModelPart part = root.getChild(channel.bone());
            BlubAnimationData.Vector value = channel.sample(time);
            float weight = frame.weight();
            switch (channel.target()) {
                case ROTATION -> {
                    float radians = (float) Math.PI / 180.0F * weight;
                    part.xRot += value.x() * radians;
                    part.yRot += value.y() * radians;
                    part.zRot += value.z() * radians;
                }
                case POSITION -> {
                    part.x += value.x() * weight;
                    part.y -= value.y() * weight;
                    part.z += value.z() * weight;
                }
                case SCALE -> BlubPartScale.set(part, 1.0F + (value.x() - 1.0F) * weight,
                        1.0F + (value.y() - 1.0F) * weight, 1.0F + (value.z() - 1.0F) * weight);
            }
        }
    }
}
