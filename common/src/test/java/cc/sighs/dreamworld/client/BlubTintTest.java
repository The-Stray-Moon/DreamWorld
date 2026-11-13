package cc.sighs.dreamworld.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class BlubTintTest {
    @Test
    void lightBlueLeavesEveryChannelUnchanged() {
        for (int pixel : new int[] {0, 0xFF81DDEE, 0x7FB6D4ED, 0xFF101010, 0xFFFFFFFF}) {
            assertEquals(pixel, BlubTint.rotateArgb(pixel, 3));
        }
    }

    @Test
    void rotationPreservesAlphaSaturationAndValue() {
        int pixel = 0x7F81DDEE;
        for (int dye : new int[] {14, 10, 13}) {
            int rotated = BlubTint.rotateArgb(pixel, dye);
            assertNotEquals(pixel, rotated);
            assertEquals(0x7F, rotated >>> 24);
            assertEquals(238, max(rotated), 1);
            assertEquals(129, min(rotated), 1);
        }
    }

    @Test
    void neutralDyesRemoveSaturationAndAdjustValue() {
        int white = BlubTint.rotateArgb(0xFF81DDEE, 0);
        int black = BlubTint.rotateArgb(0xFF81DDEE, 15);
        assertEquals(max(white), min(white));
        assertEquals(max(black), min(black));
        assertEquals(238, max(white));
        assertEquals(43, max(black));
    }

    @Test
    void abgrAndArgbPathsAgree() {
        assertEquals(swap(BlubTint.rotateArgb(0x7F81DDEE, 14)),
                BlubTint.rotateAbgr(0x7FEEDD81, 14));
    }

    @Test
    void transparentPixelsAreUnchanged() {
        for (int dye = 0; dye < 16; dye++) {
            assertEquals(0x00AABBCC, BlubTint.rotateArgb(0x00AABBCC, dye));
        }
    }

    private static int max(int pixel) {
        return Math.max((pixel >>> 16) & 255, Math.max((pixel >>> 8) & 255, pixel & 255));
    }

    private static int min(int pixel) {
        return Math.min((pixel >>> 16) & 255, Math.min((pixel >>> 8) & 255, pixel & 255));
    }

    private static int swap(int pixel) {
        return (pixel & 0xFF00FF00) | ((pixel & 255) << 16) | ((pixel >>> 16) & 255);
    }
}
