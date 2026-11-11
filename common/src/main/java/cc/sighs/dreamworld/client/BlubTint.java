package cc.sighs.dreamworld.client;

import net.minecraft.world.item.DyeColor;

/**
 * Vertex tint of a Blub's model for each dye colour.
 *
 * <p>The base texture is a neutral grey, so the tint is the colour the body is multiplied by. Light
 * blue is the original colour and keeps its own pale value instead of the darker light-blue dye
 * pigment.</p>
 */
public final class BlubTint {
    private BlubTint() {
    }

    /** {@return the red, green and blue tint of one dye colour, each in {@code [0, 1]}} */
    public static float[] floats(DyeColor color) {
        return switch (color) {
            case WHITE -> rgb(1.0F, 1.0F, 1.0F);
            case ORANGE -> rgb(0.976F, 0.502F, 0.114F);
            case MAGENTA -> rgb(0.780F, 0.306F, 0.741F);
            case LIGHT_BLUE -> rgb(0.506F, 0.867F, 0.933F);
            case YELLOW -> rgb(0.996F, 0.847F, 0.239F);
            case LIME -> rgb(0.502F, 0.780F, 0.122F);
            case PINK -> rgb(0.953F, 0.545F, 0.667F);
            case GRAY -> rgb(0.278F, 0.310F, 0.322F);
            case LIGHT_GRAY -> rgb(0.616F, 0.616F, 0.592F);
            case CYAN -> rgb(0.086F, 0.612F, 0.612F);
            case PURPLE -> rgb(0.537F, 0.196F, 0.722F);
            case BLUE -> rgb(0.235F, 0.267F, 0.667F);
            case BROWN -> rgb(0.514F, 0.329F, 0.196F);
            case GREEN -> rgb(0.369F, 0.486F, 0.086F);
            case RED -> rgb(0.690F, 0.180F, 0.149F);
            case BLACK -> rgb(0.114F, 0.114F, 0.129F);
        };
    }

    /** {@return the opaque ARGB tint of one dye colour} */
    public static int argb(DyeColor color) {
        float[] tint = floats(color);
        return 0xFF000000
                | (Math.round(tint[0] * 255.0F) << 16)
                | (Math.round(tint[1] * 255.0F) << 8)
                | Math.round(tint[2] * 255.0F);
    }

    /**
     * Multiplies an existing model colour by a dye tint, preserving its alpha.
     *
     * <p>Living renderers pass an almost transparent white for invisible bodies; multiplying the
     * alpha would make an already faded body disappear instead of keeping the fade intact.</p>
     */
    public static int multiplyArgb(int base, DyeColor color) {
        float[] tint = floats(color);
        int alpha = (base >>> 24) & 0xFF;
        int red = Math.min(255, Math.round(((base >> 16) & 0xFF) * tint[0]));
        int green = Math.min(255, Math.round(((base >> 8) & 0xFF) * tint[1]));
        int blue = Math.min(255, Math.round((base & 0xFF) * tint[2]));
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static float[] rgb(float red, float green, float blue) {
        return new float[] {red, green, blue};
    }
}
