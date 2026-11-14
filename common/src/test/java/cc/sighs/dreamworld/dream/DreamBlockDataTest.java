package cc.sighs.dreamworld.dream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class DreamBlockDataTest {
    @Test
    void keepsBlockEntityDataSeparateFromStateAndCopiesIt() {
        CompoundTag original = new CompoundTag();
        CompoundTag entity = new CompoundTag();
        entity.putString("Text", "dream banner");
        original.put("DreamWorldBlockEntity", entity);
        CompoundTag decoded = DreamBlockData.decode(original);
        assertEquals(entity, decoded);
        decoded.putString("Text", "changed");
        CompoundTag expected = new CompoundTag();
        expected.putString("Text", "dream banner");
        assertEquals(expected, entity);
    }

    @Test
    void oldStateOnlyPatchesHaveEmptyEntityData() {
        assertTrue(DreamBlockData.decode(new CompoundTag()).isEmpty());
    }
}
