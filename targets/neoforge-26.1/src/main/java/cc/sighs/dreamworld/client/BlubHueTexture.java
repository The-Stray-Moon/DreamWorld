package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.DreamWorld;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.DyeColor;

public final class BlubHueTexture extends SimpleTexture {
    private static final Map<DyeColor, Identifier> TEXTURES = new EnumMap<>(DyeColor.class);
    private final DyeColor dye;

    private BlubHueTexture(Identifier source, DyeColor dye) {
        super(source);
        this.dye = dye;
    }

    public static Identifier location(DyeColor dye, Identifier source) {
        if (dye == DyeColor.LIGHT_BLUE) {
            return source;
        }
        return TEXTURES.computeIfAbsent(dye, color -> {
            Identifier id = Identifier.fromNamespaceAndPath(DreamWorld.MOD_ID,
                    "generated/blub/" + color.getName());
            Minecraft.getInstance().getTextureManager().registerAndLoad(id,
                    new BlubHueTexture(source, color));
            return id;
        });
    }

    @Override
    public TextureContents loadContents(ResourceManager manager) throws IOException {
        TextureContents contents = super.loadContents(manager);
        NativeImage image = contents.image();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setPixel(x, y, BlubTint.rotateArgb(image.getPixel(x, y), dye));
            }
        }
        return contents;
    }
}
