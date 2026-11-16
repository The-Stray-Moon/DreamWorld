package cc.sighs.dreamworld.mixin.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.frapi.render.AbstractBlockRenderContext", remap = false)
public interface SodiumBlockContextAccess {
    @Accessor("state")
    BlockState dreamworld$state();

    @Accessor("pos")
    BlockPos dreamworld$pos();
}
