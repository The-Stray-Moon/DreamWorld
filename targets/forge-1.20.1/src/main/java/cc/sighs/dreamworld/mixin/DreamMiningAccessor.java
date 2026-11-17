package cc.sighs.dreamworld.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ServerPlayerGameMode.class)
public interface DreamMiningAccessor {
    @Accessor("player")
    ServerPlayer dreamworld$getPlayer();
}
