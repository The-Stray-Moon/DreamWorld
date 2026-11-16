package cc.sighs.dreamworld.mixin.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "org.embeddedt.embeddium.api.render.chunk.BlockRenderContext", remap = false)
public interface EmbeddiumBlockContextAccess {
    @Invoker("state")
    BlockState dreamworld$state();

    @Invoker("pos")
    BlockPos dreamworld$pos();
}
