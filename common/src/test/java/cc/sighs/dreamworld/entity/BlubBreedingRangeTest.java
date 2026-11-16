package cc.sighs.dreamworld.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

class BlubBreedingRangeTest {
    @Test
    void touchingLargeBodiesHaveNoGap() {
        assertEquals(0, BlubBreedingRange.distanceToSqr(new AABB(-6, 0, -6, 6, 12, 6),
                new AABB(6, 0, -6, 18, 12, 6)));
    }

    @Test
    void distanceUsesAllThreeAxes() {
        assertEquals(25, BlubBreedingRange.distanceToSqr(new AABB(0, 0, 0, 1, 1, 1),
                new AABB(4, 5, 0, 5, 6, 1)));
        assertEquals(9, BlubBreedingRange.distanceToSqr(new AABB(0, 0, 0, 1, 1, 1),
                new AABB(0, 0, 4, 1, 1, 5)));
    }

    @Test
    void largeBodiesDoNotAllowBreedingAcrossGaps() {
        double gap = BlubBreedingRange.distanceToSqr(new AABB(-6, 0, -6, 6, 12, 6),
                new AABB(8, 0, -6, 20, 12, 6));
        assertTrue(gap > BlubBreedingRange.CONTACT_DISTANCE * BlubBreedingRange.CONTACT_DISTANCE);
    }

    @Test
    void gapIsSymmetricAndOverlappingBodiesHaveNoGap() {
        AABB small = new AABB(0, 0, 0, 1, 1, 1);
        AABB large = new AABB(-2, -2, -2, 2, 2, 2);
        assertEquals(0, BlubBreedingRange.distanceToSqr(small, large));
        AABB far = new AABB(5, 2, 7, 6, 3, 8);
        assertEquals(BlubBreedingRange.distanceToSqr(small, far), BlubBreedingRange.distanceToSqr(far, small));
    }
}
