package cc.sighs.dreamworld.entity;

import net.minecraft.world.entity.ai.goal.BreedGoal;

public final class BlubBreedGoal extends BreedGoal {
    private final BlubEntity blub;
    private int courtshipTicks;

    public BlubBreedGoal(BlubEntity blub) {
        super(blub, 0.8D);
        this.blub = blub;
    }

    @Override
    public boolean canUse() {
        this.partner = null;
        if (!this.blub.isInLove() || this.blub.isBaby()
                || !(this.blub.getWorld() instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return false;
        }
        double nearest = BlubBreedingRange.SEARCH_DISTANCE * BlubBreedingRange.SEARCH_DISTANCE;
        for (var entity : serverLevel.getAllEntities()) {
            if (!(entity instanceof BlubEntity candidate)
                    || !this.blub.canMate(candidate) || !candidate.isAlive() || candidate.isBaby()) {
                continue;
            }
            double distance = BlubBreedingRange.distanceToSqr(this.blub.getBoundingBox(), candidate.getBoundingBox());
            if (distance < nearest) {
                this.partner = candidate;
                nearest = distance;
            }
        }
        return this.partner != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.partner != null && this.partner.isAlive() && this.blub.isAlive()
                && this.blub.canMate(this.partner) && !this.blub.isBaby() && !this.partner.isBaby()
                && this.courtshipTicks < this.adjustedTickDelay(60);
    }

    @Override
    public void tick() {
        if (this.partner == null || !this.canContinueToUse()) {
            return;
        }
        this.blub.getLookControl().setLookAt(this.partner, 10.0F, this.blub.getMaxHeadXRot());
        double distance = BlubBreedingRange.distanceToSqr(this.blub.getBoundingBox(), this.partner.getBoundingBox());
        if (distance <= BlubBreedingRange.CONTACT_DISTANCE * BlubBreedingRange.CONTACT_DISTANCE) {
            this.blub.getNavigation().stop();
        } else {
            this.blub.getNavigation().moveTo(this.partner, 0.8D);
        }
        if (++this.courtshipTicks >= this.adjustedTickDelay(60)
                && distance <= BlubBreedingRange.CONTACT_DISTANCE * BlubBreedingRange.CONTACT_DISTANCE) {
            this.breed();
        }
    }

    @Override
    public void stop() {
        super.stop();
        this.courtshipTicks = 0;
        this.blub.getNavigation().stop();
    }
}
