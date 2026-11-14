package cc.sighs.dreamworld.client.entity;

import net.minecraft.client.model.geom.ModelPart;

public final class BlubPartScale {
    public interface Scalable {
        void dreamworld$setScale(float x, float y, float z);
    }

    private BlubPartScale() {
    }

    public static void set(ModelPart part, float x, float y, float z) {
        ((Scalable) (Object) part).dreamworld$setScale(x, y, z);
    }
}
