package cc.sighs.dreamworld.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FabricAnimationConfigTest {
    @TempDir
    Path directory;

    @Test
    void newConfigsDoNotExposeObsoleteAnimationToggle() throws Exception {
        Path file = directory.resolve("dreamworld.json");
        new FabricConfig().load(file);
        assertFalse(JsonParser.parseString(Files.readString(file)).getAsJsonObject().has("useNewBlubAnimations"));
    }

    @Test
    void oldAnimationChoicesDoNotInterfereWithConfigLoading() throws Exception {
        Path file = directory.resolve("dreamworld.json");
        for (boolean choice : new boolean[] {false, true}) {
            Files.writeString(file, "{\"useNewBlubAnimations\":" + choice + ",\"ambientSkyLight\":7,\"custom\":42}");
            FabricConfig config = new FabricConfig();
            config.load(file);
            assertEquals(7, config.ambientSkyLight());
            assertEquals(42, JsonParser.parseString(Files.readString(file)).getAsJsonObject().get("custom").getAsInt());
        }
    }
}
