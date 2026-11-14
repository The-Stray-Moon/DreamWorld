package cc.sighs.dreamworld.boat;

import cc.sighs.dreamworld.dream.DreamEntities;
import cc.sighs.dreamworld.dream.DreamManager;
import cc.sighs.dreamworld.dream.DreamEntityAccess;
import cc.sighs.dreamworld.dream.DreamTerrainView;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;

public final class DreamBoatPlacement {
    private DreamBoatPlacement() {
    }

    public static boolean isDreaming(Player player) {
        return player instanceof ServerPlayer serverPlayer && DreamManager.isDreaming(serverPlayer);
    }

    public static BlockHitResult clip(Level level, Player player, ClipContext.Fluid fluid) {
        Vec3 from = player.getEyePosition();
        ClipContext context = new ClipContext(from, from.add(player.getViewVector(1).scale(DreamEntityAccess.placementRange(player))),
                ClipContext.Block.OUTLINE, fluid, player);
        return isDreaming(player) && level instanceof ServerLevel serverLevel
                ? view(serverLevel).clip(context) : level.clip(context);
    }

    public static boolean noCollision(Level level, Entity boat, AABB box, Player player) {
        if (!isDreaming(player) || !(level instanceof ServerLevel serverLevel)) {
            return level.noCollision(boat, box);
        }
        BlockGetter view = view(serverLevel);
        AABB hull = box.deflate(1.0E-7);
        for (BlockPos pos : BlockPos.betweenClosed(
                new BlockPos(net.minecraft.util.Mth.floor(hull.minX), net.minecraft.util.Mth.floor(hull.minY), net.minecraft.util.Mth.floor(hull.minZ)),
                new BlockPos(net.minecraft.util.Mth.floor(hull.maxX), net.minecraft.util.Mth.floor(hull.maxY), net.minecraft.util.Mth.floor(hull.maxZ)))) {
            var collision = view.getBlockState(pos).getCollisionShape(view, pos, CollisionContext.of(boat));
            for (AABB part : collision.toAabbs()) {
                if (part.move(pos).intersects(hull)) {
                    return false;
                }
            }
        }
        for (Entity entity : level.getEntities(boat, hull)) {
            if (entity != player && DreamEntityAccess.collides(entity, boat)
                    && (entity instanceof Player || DreamEntities.isDreamOnly(entity))) {
                return false;
            }
        }
        return level.getWorldBorder().isWithinBounds(box);
    }

    private static BlockGetter view(ServerLevel level) {
        return new DreamTerrainView(level);
    }
}
