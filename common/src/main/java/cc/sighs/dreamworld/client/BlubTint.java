package cc.sighs.dreamworld.client;

import net.minecraft.world.item.DyeColor;

/** Hue-rotation and achromatic adjustments for the Blub's original texture. */
public final class BlubTint {
    private static final int[] PIGMENTS = {
        0xF9FFFE, 0xF9801D, 0xC74EBD, 0x81DDEE,
        0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
        0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA,
        0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21
    };
    private static final float SOURCE_HUE = hue(129.0F / 255, 221.0F / 255, 238.0F / 255);

    private BlubTint() {
    }

    public static int rotateArgb(int pixel, DyeColor dye) {
        return rotateArgb(pixel, dye.getId());
    }

    public static int rotateArgb(int pixel, int dye) {
        if (dye == 3 || (pixel >>> 24) == 0) {
            return pixel;
        }
        float red = ((pixel >>> 16) & 255) / 255.0F;
        float green = ((pixel >>> 8) & 255) / 255.0F;
        float blue = (pixel & 255) / 255.0F;
        float max = Math.max(red, Math.max(green, blue));
        float min = Math.min(red, Math.min(green, blue));
        float saturation = max == 0 ? 0 : (max - min) / max;
        float value = max;
        float hue = hue(red, green, blue);
        int pigment = PIGMENTS[dye];
        float targetHue = hue(((pigment >>> 16) & 255) / 255.0F,
                ((pigment >>> 8) & 255) / 255.0F, (pigment & 255) / 255.0F);
        switch (dye) {
            case 0 -> saturation = 0;
            case 8 -> {
                saturation = 0;
                value *= 0.75F;
            }
            case 7 -> {
                saturation = 0;
                value *= 0.45F;
            }
            case 15 -> {
                saturation = 0;
                value *= 0.18F;
            }
            default -> hue = (hue + targetHue - SOURCE_HUE + 1.0F) % 1.0F;
        }
        return (pixel & 0xFF000000) | hsv(hue, saturation, value);
    }

    public static int rotateAbgr(int pixel, DyeColor dye) {
        return rotateAbgr(pixel, dye.getId());
    }

    public static int rotateAbgr(int pixel, int dye) {
        return swapRedBlue(rotateArgb(swapRedBlue(pixel), dye));
    }

    private static int swapRedBlue(int pixel) {
        return (pixel & 0xFF00FF00) | ((pixel & 255) << 16) | ((pixel >>> 16) & 255);
    }

    private static float hue(float red, float green, float blue) {
        float max = Math.max(red, Math.max(green, blue));
        float delta = max - Math.min(red, Math.min(green, blue));
        if (delta == 0) {
            return 0;
        }
        float sector = max == red ? (green - blue) / delta
                : max == green ? (blue - red) / delta + 2 : (red - green) / delta + 4;
        return (sector / 6 + 1) % 1;
    }

    private static int hsv(float hue, float saturation, float value) {
        float sector = hue * 6;
        int index = (int) sector;
        float fraction = sector - index;
        float p = value * (1 - saturation);
        float q = value * (1 - saturation * fraction);
        float t = value * (1 - saturation * (1 - fraction));
        return switch (index % 6) {
            case 0 -> rgb(value, t, p);
            case 1 -> rgb(q, value, p);
            case 2 -> rgb(p, value, t);
            case 3 -> rgb(p, q, value);
            case 4 -> rgb(t, p, value);
            default -> rgb(value, p, q);
        };
    }

    private static int rgb(float red, float green, float blue) {
        return (Math.round(red * 255) << 16) | (Math.round(green * 255) << 8)
                | Math.round(blue * 255);
    }

    public static float[] floats(DyeColor color) {
        return new float[] {1, 1, 1};
    }

    public static int argb(DyeColor color, boolean storing) {
        return storing ? 0x99FFFFFF : 0xFFFFFFFF;
    }

    public static int multiplyArgb(int base, DyeColor color, boolean storing) {
        return storing ? (Math.min(base >>> 24, 153) << 24) | (base & 0xFFFFFF) : base;
    }
}
