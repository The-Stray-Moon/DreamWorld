package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.dream.DreamBlockData;
import cc.sighs.dreamworld.net.DreamPackets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;

public final class DreamClientBlockData {
    private static final Map<BlockPos, CompoundTag> DREAM = new HashMap<>();
    private static final Map<BlockPos, CompoundTag> REAL = new HashMap<>();

    private DreamClientBlockData() {
    }

    public static void accept(List<DreamPackets.PatchEntry> entries) {
        for (DreamPackets.PatchEntry entry : entries) {
            BlockPos pos = BlockPos.of(entry.pos());
            DREAM.put(pos, DreamBlockData.decode(entry.state()));
            REAL.put(pos, DreamBlockData.decode(entry.realState()));
        }
    }

    public static void restore(Level level, BlockPos pos) {
        CompoundTag data = (DreamClientState.isDreaming() ? DREAM : REAL).get(pos);
        if (data != null) {
            DreamBlockData.restore(level, pos, data);
        }
    }

    public static void afterServerUpdate(Level level, BlockPos pos) {
        if (DreamClientState.isDreaming() && DREAM.containsKey(pos)) {
            restore(level, pos);
        } else if (REAL.containsKey(pos)) {
            REAL.put(pos.immutable(), DreamBlockData.capture(level, pos));
        }
    }

    public static void reset() {
        DREAM.clear();
        REAL.clear();
    }
}
