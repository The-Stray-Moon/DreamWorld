package cc.sighs.dreamworld.dream;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class DreamBlockEntityData {
    private DreamBlockEntityData() {
    }

    public static CompoundTag save(BlockEntity entity, Level level) {
        return entity.saveWithFullMetadata();
    }

    public static void load(BlockEntity entity, Level level, CompoundTag data) {
        entity.load(data);
    }
}
