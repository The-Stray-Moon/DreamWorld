package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.DWObjects;
import cc.sighs.dreamworld.entity.BlubEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "dreamworld", value = Dist.CLIENT)
public final class BlubClientRenderSmoke {
    private static volatile UUID adultId;
    private static volatile UUID babyId;
    private static boolean spawning;
    private static int ticks;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("dreamworld.blubRenderSmoke")) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.getSingleplayerServer() == null) {
            return;
        }
        if (!spawning) {
            spawning = true;
            var position = minecraft.player.position();
            minecraft.getSingleplayerServer().execute(() -> {
                var level = minecraft.getSingleplayerServer().overworld();
                var adult = DWObjects.BLUB.get().create(level);
                var other = DWObjects.BLUB.get().create(level);
                adult.setTamed(true);
                other.setTamed(true);
                for (var carrier : new BlubEntity[] {adult, other}) {
                    var cow = EntityType.COW.create(level);
                    cow.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE).setBaseValue(16);
                    cow.setPose(Pose.SLEEPING);
                    carrier.swallow(cow);
                }
                var baby = (BlubEntity) adult.getBreedOffspring(level, other);
                adult.setPos(position.x + 2, position.y, position.z);
                baby.setPos(position.x + 3, position.y, position.z);
                level.addFreshEntity(adult);
                level.addFreshEntity(baby);
                adultId = adult.getUUID();
                babyId = baby.getUUID();
                other.discard();
            });
            return;
        }
        if (++ticks > 300) {
            throw new IllegalStateException("Blub render smoke timed out waiting for synchronized entities");
        }
        BlubEntity adult = null;
        BlubEntity baby = null;
        for (var entity : minecraft.level.entitiesForRendering()) {
            if (entity.getUUID().equals(adultId)) adult = (BlubEntity) entity;
            if (entity.getUUID().equals(babyId)) baby = (BlubEntity) entity;
        }
        if (adult == null || baby == null || !adult.hasStoredMob() || !baby.isBaby()
                || baby.getStoredMobRenderData().isEmpty()) {
            return;
        }
        if (Math.abs(baby.getModelScale() / adult.getModelScale() - 0.5F) > 0.001) {
            throw new IllegalStateException("Client baby visual scale is not half the carrier's adult scale");
        }
        for (var blub : new BlubEntity[] {adult, baby}) {
            var base = blub.getType().getDimensions();
            if (Math.abs(blub.getBbWidth() - base.width() * blub.getModelScale()) > 0.001
                    || Math.abs(blub.getBbHeight() - base.height() * blub.getModelScale()) > 0.001
                    || Math.abs(blub.getBoundingBox().getXsize() - blub.getBbWidth()) > 0.001) {
                throw new IllegalStateException("Network-synchronized giant Blub collision bounds do not match its model");
            }
        }
        System.out.println("BLUB_HITBOX_SMOKE_PASSED: network-synchronized giant adult and inherited baby bounds match visual scale");
        DreamClientState.setDreaming(true);
        var buffers = minecraft.renderBuffers().bufferSource();
        for (var blub : new BlubEntity[] {adult, baby}) {
            var contents = BlubStoredPreview.get(blub);
            if (contents == null || contents.getType() != EntityType.COW
                    || DreamEntityVisibility.shouldHide((net.minecraft.world.entity.LivingEntity) contents)) {
                throw new IllegalStateException("Client contents preview missing or hidden by dream visibility");
            }
            var living = (net.minecraft.world.entity.LivingEntity) contents;
            int originalTick = blub.tickCount;
            float originalBodyYaw = blub.yBodyRot;
            float originalOldBodyYaw = blub.yBodyRotO;
            double previousAge = -1;
            try {
                for (int tick = 0; tick < 3; tick++) {
                    blub.tickCount = originalTick + tick;
                    blub.yBodyRotO = 179 + tick * 2;
                    blub.yBodyRot = blub.yBodyRotO + 2;
                    for (float partialTick : new float[] {0, 0.25F, 0.75F, 0.999F}) {
                        contents.setYRot(-90);
                        contents.yRotO = 90;
                        contents.setXRot(60);
                        contents.xRotO = -60;
                        living.yBodyRot = 120;
                        living.yBodyRotO = -120;
                        living.yHeadRot = -45;
                        living.yHeadRotO = 45;
                        living.hurtTime = 10;
                        living.deathTime = 5;
                        contents.setTicksFrozen(200);
                        minecraft.getEntityRenderDispatcher().getRenderer(blub).render(blub, 0, partialTick,
                                new PoseStack(), buffers, 15728880);
                        float yaw = net.minecraft.util.Mth.rotLerp(partialTick, blub.yBodyRotO, blub.yBodyRot);
                        if (Math.abs(contents.getYRot() - yaw) > 0.001F || contents.yRotO != contents.getYRot()
                                || living.yBodyRot != yaw || living.yBodyRotO != yaw
                                || living.yHeadRot != yaw || living.yHeadRotO != yaw
                                || contents.getXRot() != 0 || contents.xRotO != 0
                                || contents.xo != contents.getX() || contents.yo != contents.getY()
                                || contents.zo != contents.getZ() || contents.tickCount != blub.tickCount
                                || living.hurtTime != 0 || living.deathTime != 0 || contents.getTicksFrozen() != 0) {
                            throw new IllegalStateException("Stored preview retained stale interpolated pose or transient state");
                        }
                        double age = contents.tickCount + (double) partialTick;
                        if (age <= previousAge || contents != BlubStoredPreview.get(blub)) {
                            throw new IllegalStateException("Stored preview animation clock rewound or preview was recreated");
                        }
                        previousAge = age;
                    }
                }
            } finally {
                blub.tickCount = originalTick;
                blub.yBodyRot = originalBodyYaw;
                blub.yBodyRotO = originalOldBodyYaw;
            }
        }
        buffers.endBatch();
        System.out.println("BLUB_RENDER_SMOKE_PASSED: adult and baby native rendering kept stable pose and continuous animation across frames and ticks");
        minecraft.stop();
    }
}
