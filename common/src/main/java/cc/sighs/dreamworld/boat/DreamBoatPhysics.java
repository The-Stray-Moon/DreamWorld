package cc.sighs.dreamworld.boat;

import cc.sighs.dreamworld.dream.DreamTerrainView;
import cc.sighs.dreamworld.spi.DreamPlatform;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DreamBoatPhysics {
    private DreamBoatPhysics() {
    }

    public static boolean moveEmpty(Level level, Entity boat, Vec3 motion) {
        if (!(level instanceof ServerLevel serverLevel) || !boat.getPassengers().isEmpty()
                || !DreamPlatform.get().persistentData().get(boat).contains(DreamBoatPassengers.DREAM_BOAT)) {
            return false;
        }
        var view = new DreamTerrainView(serverLevel);
        AABB box = boat.getBoundingBox();
        AABB search = box.expandTowards(motion).inflate(1.0E-7);
        List<VoxelShape> shapes = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(
                new BlockPos(Mth.floor(search.minX), Mth.floor(search.minY), Mth.floor(search.minZ)),
                new BlockPos(Mth.floor(search.maxX), Mth.floor(search.maxY), Mth.floor(search.maxZ)))) {
            var state = view.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(view, pos, CollisionContext.of(boat));
            if (!shape.isEmpty()) {
                shapes.add(shape.move(pos.getX(), pos.getY(), pos.getZ()));
            }
            var fluid = state.getFluidState();
            if (!fluid.isEmpty()) {
                double surface = pos.getY() + (double) fluid.getHeight(view, pos);
                if (box.minY >= surface - 0.1) {
                    shapes.add(Shapes.box(pos.getX(), pos.getY(), pos.getZ(),
                            pos.getX() + 1, surface, pos.getZ() + 1));
                }
            }
        }
        double y = Shapes.collide(Direction.Axis.Y, box, shapes, motion.y);
        box = box.move(0, y, 0);
        double x = Shapes.collide(Direction.Axis.X, box, shapes, motion.x);
        box = box.move(x, 0, 0);
        double z = Shapes.collide(Direction.Axis.Z, box, shapes, motion.z);
        boat.setPos(boat.getX() + x, boat.getY() + y, boat.getZ() + z);
        boat.horizontalCollision = x != motion.x || z != motion.z;
        boat.verticalCollision = y != motion.y;
        boat.setOnGround(boat.verticalCollision && motion.y < 0);
        boat.setDeltaMovement(x == motion.x ? motion.x : 0, y == motion.y ? motion.y : 0,
                z == motion.z ? motion.z : 0);
        return true;
    }
}
