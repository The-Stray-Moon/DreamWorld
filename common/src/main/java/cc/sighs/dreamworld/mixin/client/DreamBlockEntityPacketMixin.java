package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.DreamClientBlockData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class DreamBlockEntityPacketMixin {
    @Inject(method = "handleBlockEntityData", at = @At("TAIL"))
    private void dreamworld$keepDreamData(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            DreamClientBlockData.afterServerUpdate(level, packet.getPos());
        }
    }
}
