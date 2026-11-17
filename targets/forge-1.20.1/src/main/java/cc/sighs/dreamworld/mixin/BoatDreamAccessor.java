package cc.sighs.dreamworld.mixin;

import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Boat.class)
public interface BoatDreamAccessor {
    @Accessor("deltaRotation")
    float dreamworld$getDeltaRotation();

    @Accessor("deltaRotation")
    void dreamworld$setDeltaRotation(float value);

    @Accessor("inputDown")
    boolean dreamworld$isInputDown();

    @Accessor("status")
    Boat.Status dreamworld$getStatus();

    @Accessor("oldStatus")
    Boat.Status dreamworld$getOldStatus();
}
