package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.DreamWorld;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.DyeColor;

public final class BlubHueTexture extends SimpleTexture {
    private static final Map<DyeColor, ResourceLocation> TEXTURES = new EnumMap<>(DyeColor.class);
    private final DyeColor dye;

    private BlubHueTexture(ResourceLocation source, DyeColor dye) {
        super(source);
        this.dye = dye;
    }

    public static ResourceLocation location(DyeColor dye, ResourceLocation source) {
        if (dye == DyeColor.LIGHT_BLUE) {
            return source;
        }
        return TEXTURES.computeIfAbsent(dye, color -> {
            ResourceLocation id = cc.sighs.dreamworld.spi.DreamPlatform.get().id(
                    "generated/blub/" + color.getName());
            Minecraft.getInstance().getTextureManager().register(id, new BlubHueTexture(source, color));
            return id;
        });
    }

    @Override
    protected TextureImage getTextureImage(ResourceManager manager) {
        TextureImage contents = super.getTextureImage(manager);
        try {
            NativeImage image = contents.getImage();
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    image.setPixelRGBA(x, y, BlubTint.rotateAbgr(image.getPixelRGBA(x, y), dye));
                }
            }
            return contents;
        } catch (IOException exception) {
            contents.close();
            return new TextureImage(exception);
        }
    }
}
