package cc.sighs.dreamworld.dream;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class DreamEntityAccess {
    private DreamEntityAccess() {
    }

    public static boolean onGround(Entity entity) {
        return entity.onGround();
    }

    public static double placementRange(Player player) {
        return 5.0D;
    }

    public static int minY(Level level) {
        return level.getMinBuildHeight();
    }

    public static boolean collides(Entity entity, Entity boat) {
        return entity.canBeCollidedWith();
    }
}
