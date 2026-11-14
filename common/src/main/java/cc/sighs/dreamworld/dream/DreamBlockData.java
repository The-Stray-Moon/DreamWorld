package cc.sighs.dreamworld.dream;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class DreamBlockData {
    private static final String BLOCK_ENTITY = "DreamWorldBlockEntity";

    private DreamBlockData() {
    }

    public static CompoundTag capture(Level level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity == null ? new CompoundTag() : DreamBlockEntityData.save(entity, level);
    }

    public static CompoundTag encode(BlockState state, CompoundTag data) {
        CompoundTag tag = NbtUtils.writeBlockState(state);
        if (!data.isEmpty()) {
            tag.put(BLOCK_ENTITY, data.copy());
        }
        return tag;
    }

    public static CompoundTag decode(CompoundTag tag) {
        return tag.get(BLOCK_ENTITY) instanceof CompoundTag data ? data.copy() : new CompoundTag();
    }

    public static void restore(Level level, BlockPos pos, CompoundTag data) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof EntityBlock block)) {
            return;
        }
        BlockEntity entity = block.newBlockEntity(pos, state);
        if (entity == null) {
            return;
        }
        level.removeBlockEntity(pos);
        if (!data.isEmpty()) {
            CompoundTag moved = data.copy();
            moved.putInt("x", pos.getX());
            moved.putInt("y", pos.getY());
            moved.putInt("z", pos.getZ());
            DreamBlockEntityData.load(entity, level, moved);
        }
        level.setBlockEntity(entity);
        entity.setChanged();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }
}
