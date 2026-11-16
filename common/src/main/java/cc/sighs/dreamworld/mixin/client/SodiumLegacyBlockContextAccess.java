package cc.sighs.dreamworld.mixin.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext", remap = false)
public interface SodiumLegacyBlockContextAccess {
    @Invoker("state")
    BlockState dreamworld$state();

    @Invoker("pos")
    BlockPos dreamworld$pos();
}
