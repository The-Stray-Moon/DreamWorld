package cc.sighs.dreamworld.client.entity;

import net.minecraft.client.model.geom.ModelPart;

public final class BlubPartScale {
    private BlubPartScale() {
    }

    public static void set(ModelPart part, float x, float y, float z) {
        part.xScale = x;
        part.yScale = y;
        part.zScale = z;
    }
}
