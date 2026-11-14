package cc.sighs.dreamworld.client.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class BlubAnimationDataTest {
    @Test
    void importsEveryClipAndKeyframe() {
        assertEquals(Set.of("Idle", "walk", "down", "down2", "down3", "scared_run"), BlubAnimationData.CLIPS.keySet());
        int frames = BlubAnimationData.CLIPS.values().stream().flatMap(clip -> clip.channels().stream())
                .mapToInt(channel -> channel.keys().size()).sum();
        assertEquals(498, frames);
        assertEquals(1.375F, BlubAnimationData.CLIPS.get("Idle").length());
        assertEquals(1.57F, BlubAnimationData.CLIPS.get("walk").length());
        assertEquals(0.8517F, BlubAnimationData.CLIPS.get("scared_run").length());
    }

    @Test
    void everyChannelSamplesItsKeyframesAndStaysFinite() {
        Set<String> bones = Set.of("Body", "Left_Hand", "Right_Hand", "Left_Leg", "Right_Leg", "Left_Ear", "Right_Ear");
        for (var clip : BlubAnimationData.CLIPS.values()) {
            assertTrue(clip.length() > 0.0F);
            for (var channel : clip.channels()) {
                assertTrue(bones.contains(channel.bone()));
                for (var key : channel.keys()) {
                    var sampled = channel.sample(key.time());
                    assertEquals(key.value().x(), sampled.x(), 0.0001F);
                    assertEquals(key.value().y(), sampled.y(), 0.0001F);
                    assertEquals(key.value().z(), sampled.z(), 0.0001F);
                }
                for (float t = 0.0F; t < clip.length() * 2; t += 0.01F) {
                    var value = channel.sample(clip.time(t));
                    assertTrue(Float.isFinite(value.x()) && Float.isFinite(value.y()) && Float.isFinite(value.z()));
                }
            }
        }
    }

    @Test
    void standingMovementAndRestingChooseSeparateClips() {
        var timeline = new BlubAnimationPlayer.Timeline();
        assertEquals("Idle", timeline.frame(false, 0, 0, 0, false).clip());
        assertEquals("walk", timeline.frame(false, 1, 1, 0.8F, false).clip());
        assertEquals("scared_run", timeline.frame(false, 2, 2, 0.06F, true).clip());
        assertEquals("down", timeline.frame(true, 10, 2, 0, true).clip());
        assertEquals("down2", timeline.frame(true, 30, 2, 0, true).clip());
        assertEquals("down3", timeline.frame(false, 40, 2, 0, true).clip());
        assertEquals("Idle", timeline.frame(false, 62, 2, 0, true).clip());
    }

    @Test
    void timelinesArePerEntityAndRestingDoesNotRestart() {
        var resting = new BlubAnimationPlayer.Timeline();
        var moving = new BlubAnimationPlayer.Timeline();
        resting.frame(true, 0, 0, 0, false);
        assertEquals("walk", moving.frame(false, 0, 1, 0.2F, false).clip());
        assertEquals("down2", resting.frame(true, 25, 0, 0, false).clip());
        assertEquals("walk", moving.frame(false, 25, 10, 0.2F, false).clip());
        assertTrue(resting.frame(true, 30, 0, 0, false).time() > resting.frame(true, 25, 0, 0, false).time());
    }

    @Test
    void orderChangesRestartMovementClipWithoutSpeedThresholds() {
        var timeline = new BlubAnimationPlayer.Timeline();
        assertEquals("walk", timeline.frame(false, 0, 0, 0.8F, false).clip());
        assertEquals(0.5F, timeline.frame(false, 10, 0, 0.8F, false).time(), 0.00001F);
        var following = timeline.frame(false, 11, 0, 0.06F, true);
        assertEquals("scared_run", following.clip());
        assertEquals(0, following.time());
        assertEquals("scared_run", timeline.frame(false, 21, 0, 0.8F, true).clip());
        assertEquals("walk", timeline.frame(false, 22, 0, 0.8F, false).clip());
        assertEquals("Idle", timeline.frame(false, 23, 0, 0, true).clip());
    }

    @Test
    void walkingAdvancesWithTimeEvenAtSlowMovement() {
        var timeline = new BlubAnimationPlayer.Timeline();
        var first = timeline.frame(false, 100, 1, 0.06F, false);
        var next = timeline.frame(false, 110, 1, 0.06F, false);
        assertEquals("walk", first.clip());
        assertEquals(0.5F, next.time() - first.time(), 0.00001F);
        assertEquals(1.0F, next.weight());
    }

    @Test
    void loopsWrapAndTransitionsHoldTheirLastPose() {
        var idle = BlubAnimationData.CLIPS.get("Idle");
        assertTrue(idle.loop());
        assertEquals(0.25F, idle.time(idle.length() + 0.25F), 0.00001F);
        var down = BlubAnimationData.CLIPS.get("down");
        assertFalse(down.loop());
        assertEquals(down.length(), down.time(100));
    }
}
