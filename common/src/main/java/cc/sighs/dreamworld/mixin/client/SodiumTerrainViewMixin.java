package cc.sighs.dreamworld.mixin.client;

import cc.sighs.dreamworld.client.SodiumTerrainView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class SodiumTerrainViewMixin implements SodiumTerrainView {
}
