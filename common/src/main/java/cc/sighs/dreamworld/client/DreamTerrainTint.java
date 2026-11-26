package cc.sighs.dreamworld.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class DreamTerrainTint {
    private DreamTerrainTint() {
    }

    public static int block(int argb, BlockState state, BlockPos pos) {
        if (!DreamTransition.visualDreaming() || pos == null || DreamClientPatches.isIntruded(pos)) {
            return argb;
        }
        float[] rgb = DreamBlockTint.transformFor(state, ((argb >>> 16) & 255) / 255.0F,
                ((argb >>> 8) & 255) / 255.0F, (argb & 255) / 255.0F);
        return (argb & 0xFF000000) | (Math.round(rgb[0] * 255) << 16)
                | (Math.round(rgb[1] * 255) << 8) | Math.round(rgb[2] * 255);
    }

    public static int water(int argb, BlockPos pos) {
        return DreamTransition.visualDreaming() && pos != null && !DreamClientPatches.isIntruded(pos)
                ? DreamBlockTint.tintFluid(argb) : argb;
    }

    public static int swapRedBlue(int color) {
        return (color & 0xFF00FF00) | ((color >>> 16) & 255) | ((color & 255) << 16);
    }
}
