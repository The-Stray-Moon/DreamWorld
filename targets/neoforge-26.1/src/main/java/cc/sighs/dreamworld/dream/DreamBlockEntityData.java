package cc.sighs.dreamworld.dream;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;

public final class DreamBlockEntityData {
    private DreamBlockEntityData() {
    }

    public static CompoundTag save(BlockEntity entity, Level level) {
        return entity.saveWithFullMetadata(level.registryAccess());
    }

    public static void load(BlockEntity entity, Level level, CompoundTag data) {
        entity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data));
    }
}
