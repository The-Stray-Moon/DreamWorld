package cc.sighs.dreamworld.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class DreamTerrainTintTest {
    @Test
    void swapsOnlyRedAndBlue() {
        assertEquals(0x7F563412, DreamTerrainTint.swapRedBlue(0x7F123456));
        assertEquals(0x00123456, DreamTerrainTint.swapRedBlue(0x00563412));
    }

    @Test
    void conversionIsReversible() {
        for (int color : new int[] {0, -1, 0x80123456, 0xFF00FF00, 0x00FF0000}) {
            assertEquals(color, DreamTerrainTint.swapRedBlue(DreamTerrainTint.swapRedBlue(color)));
        }
    }

    @Test
    void wakingColorsAreUnchanged() {
        assertEquals(0x7F123456, DreamTerrainTint.block(0x7F123456, null, BlockPos.ZERO));
        assertEquals(0x80123456, DreamTerrainTint.water(0x80123456, BlockPos.ZERO));
    }
}
