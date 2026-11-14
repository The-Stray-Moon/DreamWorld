package cc.sighs.dreamworld.client.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BlubAnimationData {
    public static final Map<String, Clip> CLIPS = load();

    public enum Target {
        ROTATION, POSITION, SCALE
    }

    public record Vector(float x, float y, float z) {
    }

    public record Key(float time, Vector value, boolean smooth) {
    }

    public record Channel(String bone, Target target, List<Key> keys) {
        public Vector sample(float time) {
            if (time <= keys.get(0).time()) {
                return keys.get(0).value();
            }
            int end = 1;
            while (end < keys.size() && time > keys.get(end).time()) {
                end++;
            }
            if (end == keys.size()) {
                return keys.get(end - 1).value();
            }
            Key from = keys.get(end - 1);
            Key to = keys.get(end);
            float fraction = (time - from.time()) / (to.time() - from.time());
            Vector before = keys.get(Math.max(0, end - 2)).value();
            Vector after = keys.get(Math.min(keys.size() - 1, end + 1)).value();
            return new Vector(
                    interpolate(before.x(), from.value().x(), to.value().x(), after.x(), fraction, to.smooth()),
                    interpolate(before.y(), from.value().y(), to.value().y(), after.y(), fraction, to.smooth()),
                    interpolate(before.z(), from.value().z(), to.value().z(), after.z(), fraction, to.smooth()));
        }
    }

    public record Clip(float length, boolean loop, List<Channel> channels) {
        public float time(float seconds) {
            return loop ? Math.max(0.0F, seconds) % length : Math.max(0.0F, Math.min(length, seconds));
        }
    }

    private BlubAnimationData() {
    }

    private static float interpolate(float before, float from, float to, float after, float t, boolean smooth) {
        if (!smooth) {
            return from + (to - from) * t;
        }
        return 0.5F * (2.0F * from + (to - before) * t
                + (2.0F * before - 5.0F * from + 4.0F * to - after) * t * t
                + (3.0F * from - before - 3.0F * to + after) * t * t * t);
    }

    private static Map<String, Clip> load() {
        var stream = BlubAnimationData.class.getResourceAsStream("/assets/dreamworld/animations/blub_v2.json");
        if (stream == null) {
            throw new IllegalStateException("Missing Blub animation data");
        }
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Map<String, Clip> result = new LinkedHashMap<>();
            JsonObject data = JsonParser.parseReader(reader).getAsJsonObject();
            for (var entry : data.entrySet()) {
                JsonObject clip = entry.getValue().getAsJsonObject();
                List<Channel> channels = new ArrayList<>();
                for (JsonElement element : clip.getAsJsonArray("channels")) {
                    JsonArray channel = element.getAsJsonArray();
                    List<Key> keys = new ArrayList<>();
                    for (JsonElement frame : channel.get(2).getAsJsonArray()) {
                        JsonArray key = frame.getAsJsonArray();
                        keys.add(new Key(key.get(0).getAsFloat(), new Vector(key.get(1).getAsFloat(),
                                key.get(2).getAsFloat(), key.get(3).getAsFloat()), key.get(4).getAsBoolean()));
                    }
                    channels.add(new Channel(channel.get(0).getAsString(),
                            Target.valueOf(channel.get(1).getAsString()), List.copyOf(keys)));
                }
                result.put(entry.getKey(), new Clip(clip.get("length").getAsFloat(),
                        clip.get("loop").getAsBoolean(), List.copyOf(channels)));
            }
            return Map.copyOf(result);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read Blub animation data", exception);
        }
    }
}
