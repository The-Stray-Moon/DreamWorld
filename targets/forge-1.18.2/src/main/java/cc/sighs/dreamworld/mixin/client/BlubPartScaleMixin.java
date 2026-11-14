package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.entity.BlubPartScale;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
public abstract class BlubPartScaleMixin implements BlubPartScale.Scalable {
    @Unique
    private float dreamworld$scaleX = 1.0F;
    @Unique
    private float dreamworld$scaleY = 1.0F;
    @Unique
    private float dreamworld$scaleZ = 1.0F;

    @Override
    public void dreamworld$setScale(float x, float y, float z) {
        dreamworld$scaleX = x;
        dreamworld$scaleY = y;
        dreamworld$scaleZ = z;
    }

    @Inject(method = "translateAndRotate", at = @At("TAIL"))
    private void dreamworld$scalePart(PoseStack pose, CallbackInfo ci) {
        if (dreamworld$scaleX != 1.0F || dreamworld$scaleY != 1.0F || dreamworld$scaleZ != 1.0F) {
            pose.scale(dreamworld$scaleX, dreamworld$scaleY, dreamworld$scaleZ);
        }
    }
}
