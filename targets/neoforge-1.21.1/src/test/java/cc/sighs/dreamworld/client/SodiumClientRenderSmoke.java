package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.net.DreamPackets;
import java.util.List;
import java.util.concurrent.atomic.AtomicIntegerArray;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "dreamworld", value = Dist.CLIENT)
public final class SodiumClientRenderSmoke {
    private static final AtomicIntegerArray COUNTS = new AtomicIntegerArray(9);
    private static volatile int stage = -1;
    private static volatile BlockPos origin;
    private static int ticks;
    private static int elapsed;
    private static boolean finished;

    public static void record(boolean water, int input, int output, BlockPos pos) {
        COUNTS.incrementAndGet(water ? 7 : 6);
        int current = stage;
        if (water && current == 0 && COUNTS.getAndIncrement(8) < 20) {
            System.out.println("SODIUM_QA_WATER: pos=" + pos + " input=" + Integer.toHexString(input)
                    + " output=" + Integer.toHexString(output));
        }
        BlockPos start = origin;
        if (current < 0 || start == null || pos == null || pos.getY() != start.getY()
                || pos.getZ() < start.getZ() || pos.getZ() > start.getZ() + 2) {
            return;
        }
        int offset = pos.getX() - start.getX();
        if (offset < 0 || offset > 11) return;
        boolean intruded = offset >= 8;
        if ((input >>> 24) != (output >>> 24)) {
            throw new AssertionError("Sodium tint changed vertex alpha");
        }
        if (current == 0 && !intruded && input != output) COUNTS.incrementAndGet(water ? 1 : 0);
        if (current == 1 && !intruded && input == output) COUNTS.incrementAndGet(water ? 3 : 2);
        if (current == 2 && intruded && input == output) COUNTS.incrementAndGet(water ? 5 : 4);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("dreamworld.sodiumRenderSmoke") || finished) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        mc.player.setYRot(-45);
        mc.player.setXRot(35);
        if (++elapsed % 200 == 0) {
            System.out.println("SODIUM_QA_PROGRESS: stage=" + stage + " counters=" + COUNTS
                    + " dreaming=" + DreamClientState.isDreaming() + " origin=" + origin
                    + " water=" + (origin == null ? null : mc.level.getBlockState(origin.offset(2, 0, 0))));
        }
        if (elapsed > 1200) throw new AssertionError("Sodium mesh test timed out at stage " + stage + " counters=" + COUNTS);
        if (origin == null) {
            origin = mc.player.blockPosition().offset(2, 0, 2).immutable();
            mc.getSingleplayerServer().execute(() -> {
                var level = mc.getSingleplayerServer().overworld();
                for (int x = 0; x < 12; x++) for (int z = 0; z < 3; z++) {
                    var pos = origin.offset(x, 0, z);
                    for (int y = 1; y <= 6; y++) {
                        level.setBlockAndUpdate(pos.above(y), Blocks.AIR.defaultBlockState());
                    }
                    level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                    level.setBlockAndUpdate(pos, (x % 4 < 2 ? Blocks.STONE : Blocks.WATER).defaultBlockState());
                }
            });
            return;
        }
        if (stage == -1 && ++ticks >= 80) {
            stage = 0;
            ticks = 0;
            DreamClientPatches.reset();
            DreamClientState.setDreaming(true);
            mc.levelRenderer.allChanged();
        } else if (stage == 0 && COUNTS.get(0) > 0 && COUNTS.get(1) > 0) {
            stage = 1;
            DreamClientState.setDreaming(false);
            mc.levelRenderer.allChanged();
        } else if (stage == 1 && COUNTS.get(2) > 0 && COUNTS.get(3) > 0) {
            for (int x = 8; x < 12; x++) for (int z = 0; z < 3; z++) {
                var pos = origin.offset(x, 0, z);
                var state = NbtUtils.writeBlockState(mc.level.getBlockState(pos));
                DreamClientPatches.accept(new ChunkPos(pos).toLong(), List.of(
                        new DreamPackets.PatchEntry(pos.asLong(), state, state, true)));
            }
            stage = 2;
            DreamClientState.setDreaming(true);
            mc.levelRenderer.allChanged();
        } else if (stage == 2 && COUNTS.get(4) > 0 && COUNTS.get(5) > 0) {
            finished = true;
            System.out.println("SODIUM_RENDER_SMOKE_PASSED: real chunk meshes tinted blocks/water, restored waking colors and preserved intrusion/alpha");
            mc.stop();
        }
    }
}
