package cc.sighs.dreamworld.entity;

import net.minecraft.world.phys.AABB;

public final class BlubBreedingRange {
    public static final double SEARCH_DISTANCE = 8.0D;
    public static final double CONTACT_DISTANCE = 1.0D;

    private BlubBreedingRange() {
    }

    public static double distanceToSqr(AABB first, AABB second) {
        double x = Math.max(0.0D, Math.max(first.minX - second.maxX, second.minX - first.maxX));
        double y = Math.max(0.0D, Math.max(first.minY - second.maxY, second.minY - first.maxY));
        double z = Math.max(0.0D, Math.max(first.minZ - second.maxZ, second.minZ - first.maxZ));
        return x * x + y * y + z * z;
    }
}
