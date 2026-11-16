package cc.sighs.dreamworld.dream;

import cc.sighs.dreamworld.DWObjects;
import cc.sighs.dreamworld.boat.DreamBoatPassengers;
import cc.sighs.dreamworld.spi.DreamPlatform;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("dreamworld")
@PrefixGameTestTemplate(false)
public class DreamRegressionGameTests {
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void grindStack(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        GrindstoneMenu menu = new GrindstoneMenu(1, player.getInventory(),
                ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)));
        for (int count : new int[] {1, 16, 64}) {
            menu.getSlot(0).set(new ItemStack(DWObjects.DREAM_CRYSTAL.get(), count));
            ItemStack output = menu.getSlot(2).getItem().copy();
            helper.assertTrue(output.is(DWObjects.DREAM_POWDER.get()) && output.getCount() == count,
                    "Grinding must preserve stack count");
            menu.getSlot(2).onTake(player, output);
            helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Grinding must consume input");
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void anchorsAndBlockEntities(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos real = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos dream = helper.absolutePos(new BlockPos(5, 2, 1));
        player.setPos(real.getX(), real.getY(), real.getZ());
        DreamManager.setBlockAnchor(player, level.dimension(), real, false);
        DreamManager.setBlockAnchor(player, level.dimension(), dream, true);
        level.setBlock(real, Blocks.WHITE_BANNER.defaultBlockState(), 3);
        BannerBlockEntity banner = (BannerBlockEntity) level.getBlockEntity(real);
        ItemStack bannerItem = net.minecraft.world.entity.raid.Raid.getLeaderBannerInstance(
                level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BANNER_PATTERN));
        bannerItem.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Intruded banner"));
        banner.fromItem(bannerItem, net.minecraft.world.item.DyeColor.WHITE);
        CompoundTag original = DreamBlockData.capture(level, real);
        DreamIntrusion.breakBlock(player, level, real);
        helper.assertTrue(DreamPatches.get(level).blockEntityAt(level, dream).equals(original),
                "Reality-to-dream must preserve banner NBT");
        DreamManager.setDreaming(player, true);
        player.setPos(dream.getX() + 10, dream.getY(), dream.getZ() + 10);
        helper.assertTrue(DreamManager.intrusionTarget(player, dream).equals(real),
                "Both anchors must override the moving player's position");
        DreamIntrusion.breakBlock(player, level, dream);
        helper.assertTrue(DreamBlockData.capture(level, real).equals(original),
                "Dream-to-reality must restore banner NBT");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void boatReloadAndSnow(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        DreamManager.setDreaming(player, true);
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(pos, Blocks.POWDER_SNOW.defaultBlockState(), 3);
        Boat boat = new Boat(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        level.addFreshEntity(boat);
        player.startRiding(boat);
        DreamBoatPassengers.tick(boat);
        helper.assertTrue(!level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.of(boat)).isEmpty(),
                "Dream boat must collide with powder snow");
        CompoundTag saved = new CompoundTag();
        boat.saveWithoutId(saved);
        player.stopRiding();
        boat.discard();
        Boat restored = new Boat(EntityType.BOAT, level);
        restored.load(saved);
        restored.setUUID(UUID.randomUUID());
        level.addFreshEntity(restored);
        var pig = EntityType.PIG.create(level);
        helper.assertTrue(DreamBoatPassengers.blocksRealPassenger(restored, pig),
                "Reloaded empty dream boat must reject reality mobs");
        player.startRiding(restored);
        helper.assertTrue(restored.getGroundFriction() >= 0.9465F,
                "Reloaded boat must regain dream friction");
        restored.discard();
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void bedSleepEntersDream(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos bed = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(bed.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(bed, Blocks.RED_BED.defaultBlockState(), 3);
        player.setPos(bed.getX(), bed.getY() + 1.0, bed.getZ());
        DreamPlatform.get().addEffect(player, DWObjects.DREAM_WALK, 1200, 0);
        player.startSleeping(bed);
        var players = java.util.List.of(player);
        try {
            DreamSleepEvents.tick(players);
            helper.assertTrue(!DreamManager.isDreaming(player), "Bed sleep must respect entry delay");
            for (int i = 0; i < DreamPlatform.get().config().dreamEntryDelayTicks(); i++) {
                DreamSleepEvents.tick(players);
            }
            helper.assertTrue(DreamManager.isDreaming(player), "Bed sleep with dream walk must enter dream");
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tunnelDismountStaysInPlace(GameTestHelper helper) {
        checkTunnelExit(helper, true);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void emptyTunnelBoatStaysInPlace(GameTestHelper helper) {
        checkTunnelExit(helper, false);
    }

    private static void checkTunnelExit(GameTestHelper helper, boolean dismount) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        DreamManager.setDreaming(player, true);
        BlockPos from = helper.absolutePos(new BlockPos(2, 5, 2));
        BlockPos to = from.offset(0, 0, 20);
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        GraffitiRegistry.add(level, first, from);
        GraffitiRegistry.add(level, second, to);
        Boat boat = new Boat(level, from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5);
        level.addFreshEntity(boat);
        player.startRiding(boat);
        var tunnel = (cc.sighs.dreamworld.boat.DreamTunnelBoat) boat;
        try {
            helper.assertTrue(tunnel.attachDreamTunnel(new cc.sighs.dreamworld.boat.TunnelGeometry.Pair(from, to)),
                    "Boat must attach before testing tunnel exit");
            var midpoint = boat.position().add(0.0, 0.0, 10.0);
            boat.absMoveTo(midpoint.x, midpoint.y, midpoint.z, boat.getYRot(), boat.getXRot());
            boat.positionRider(player);
            var playerPosition = player.position();
            boat.setDeltaMovement(0.0, 0.0, 1.0);
            if (dismount) {
                player.stopRiding();
                helper.assertTrue(!tunnel.inDreamTunnel(), "Dismount must detach before the next boat tick");
                helper.assertTrue(player.position().distanceToSqr(playerPosition) < 1.0E-8,
                        "Dismount must keep the player at the exit position");
            } else {
                player.removeVehicle();
            }
            boat.tick();
            helper.assertTrue(!tunnel.inDreamTunnel() && !boat.noPhysics,
                    "An empty boat must leave the tunnel before simulating movement");
            helper.assertTrue(boat.position().distanceToSqr(midpoint) < 0.01,
                    "The boat must stay at the midpoint instead of snapping to the tunnel entrance");
            helper.assertTrue(!player.isPassenger(), "The player must be dismounted");
        } finally {
            GraffitiRegistry.remove(level, first);
            GraffitiRegistry.remove(level, second);
            boat.discard();
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void singleAnchorMovesCreatures(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos body = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos anchor = body.offset(30, 0, 0);
        player.setPos(body.getX(), body.getY(), body.getZ());
        try {
            for (boolean anchorSide : new boolean[] {false, true}) {
                DreamManager.clearAnchor(player);
                DreamManager.setBlockAnchor(player, level.dimension(), anchor, anchorSide);
                for (boolean creatureSide : new boolean[] {false, true}) {
                    DreamManager.setDreaming(player, creatureSide);
                    checkCreatureTransfer(helper, player, body.offset(0, 0, 3), creatureSide,
                            anchor.offset(0, 0, 3));
                }
            }
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void crossLayerAttacksUseCreatureAnchors(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos real = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos dream = real.offset(30, 0, 0);
        DreamManager.setBlockAnchor(player, level.dimension(), real, false);
        DreamManager.setBlockAnchor(player, level.dimension(), dream, true);
        player.setPos(real.getX() + 20, real.getY(), real.getZ() + 20);
        try {
            DreamManager.setDreaming(player, true);
            checkCreatureTransfer(helper, player, real.offset(0, 0, 3), false, dream.offset(0, 0, 3));
            DreamManager.setDreaming(player, false);
            checkCreatureTransfer(helper, player, dream.offset(0, 0, 3), true, real.offset(0, 0, 3));
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    private static void checkCreatureTransfer(GameTestHelper helper, ServerPlayer player, BlockPos source,
            boolean sourceDreamSide, BlockPos expected) {
        var level = helper.getLevel();
        var pig = EntityType.PIG.create(level);
        String marker = UUID.randomUUID().toString();
        pig.setCustomName(Component.literal(marker));
        pig.moveTo(source.getX() + 0.5, source.getY(), source.getZ() + 0.5);
        DreamEntities.setDreamOnly(pig, sourceDreamSide);
        level.addFreshEntity(pig);
        net.minecraft.world.entity.Entity copy = null;
        try {
            DreamIntrusion.transferLiving(player, level, pig);
            for (var entity : level.getAllEntities()) {
                if (entity != pig && marker.equals(entity.getName().getString())) {
                    copy = entity;
                    break;
                }
            }
            helper.assertTrue(copy != null && DreamEntities.isDreamOnly(copy) != sourceDreamSide,
                    "Creature must move to the opposite layer");
            helper.assertTrue(copy.blockPosition().equals(expected), "Creature must arrive relative to its layer's anchors");
        } finally {
            if (copy != null) {
                copy.discard();
            }
            pig.discard();
        }
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void interruptedNormalSleepDoesNotProduceClay(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos bed = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(bed.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(bed, Blocks.RED_BED.defaultBlockState(), 3);
        player.startSleeping(bed);
        int before = level.getEntitiesOfClass(cc.sighs.dreamworld.entity.DreamClayEntity.class,
                player.getBoundingBox().inflate(8)).size();
        player.stopSleepInBed(true, true);
        int after = level.getEntitiesOfClass(cc.sighs.dreamworld.entity.DreamClayEntity.class,
                player.getBoundingBox().inflate(8)).size();
        helper.assertTrue(after == before, "Waking before deep sleep must not produce dream clay");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void normalSleepRewardRequiresDeepSleep(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos bed = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(bed.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(bed, Blocks.RED_BED.defaultBlockState(), 3);
        long previousTime = level.getDayTime();
        level.setDayTime(18000);
        level.updateSkyBrightness();
        try {
            player.startSleeping(bed);
            for (int i = 0; i < 99; i++) {
                player.doTick();
            }
            helper.assertTrue(!player.isSleepingLongEnough(), "99 ticks must not complete normal sleep");
            var area = player.getBoundingBox().inflate(8);
            int before = level.getEntitiesOfClass(cc.sighs.dreamworld.entity.DreamClayEntity.class, area).size();
            player.doTick();
            helper.assertTrue(player.isSleepingLongEnough(), "100 ticks must complete normal sleep");
            player.stopSleepInBed(true, true);
            int after = level.getEntitiesOfClass(cc.sighs.dreamworld.entity.DreamClayEntity.class, area).size();
            helper.assertTrue(after == before + 1, "A completed normal sleep must still produce exactly one clay");
        } finally {
            level.setDayTime(previousTime);
            level.updateSkyBrightness();
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dreamSwordHurtsAndReturnsDreamCreatures(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        DreamManager.setDreaming(player, true);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                new ItemStack(DWObjects.DREAM_ALLOY_SWORD.get()));
        var cow = EntityType.COW.create(level);
        String marker = UUID.randomUUID().toString();
        cow.setCustomName(Component.literal(marker));
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        cow.moveTo(pos.getX(), pos.getY(), pos.getZ());
        DreamEntities.setDreamOnly(cow, true);
        level.addFreshEntity(cow);
        try {
            float before = cow.getHealth();
            cow.hurt(level.damageSources().playerAttack(player), 3);
            helper.assertTrue(cow.getHealth() == before - 3, "Dream sword must reduce dream creature health");
            cow.invulnerableTime = 0;
            cow.hurt(level.damageSources().generic(), 2);
            helper.assertTrue(cow.getHealth() == before - 3, "Dream creatures must retain environmental immunity");
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            cow.hurt(level.damageSources().playerAttack(player), 2);
            helper.assertTrue(cow.getHealth() == before - 3, "Empty hand must not hurt dream creatures");
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    new ItemStack(DWObjects.DREAM_ALLOY_SWORD.get()));
            cow.hurt(level.damageSources().playerAttack(player), 100);
            helper.assertTrue(cow.isRemoved(), "A lethal sword hit must intrude instead of killing");
            boolean returned = false;
            for (var entity : level.getAllEntities()) {
                if (entity != cow && marker.equals(entity.getName().getString())) {
                    returned = !DreamEntities.isDreamOnly(entity) && entity.isAlive();
                    entity.discard();
                    break;
                }
            }
            helper.assertTrue(returned, "Dream sword must return the living creature to reality");
        } finally {
            cow.discard();
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dreamMovementEnablesCriticalSwordDamage(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                new ItemStack(DWObjects.DREAM_ALLOY_SWORD.get()));
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        var normal = EntityType.COW.create(level);
        var critical = EntityType.COW.create(level);
        normal.moveTo(pos.getX() + 1, pos.getY(), pos.getZ());
        critical.moveTo(pos.getX() - 1, pos.getY(), pos.getZ());
        normal.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        critical.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100);
        normal.setHealth(100);
        critical.setHealth(100);
        level.addFreshEntity(normal);
        level.addFreshEntity(critical);
        var silentConnection = player.connection;
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        var handler = new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                connection, player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(), false));
        player.connection = silentConnection;
        try {
            for (int i = 0; i < 30; i++) {
                player.doTick();
            }
            player.setPos(pos.getX(), pos.getY(), pos.getZ());
            DreamManager.setDreaming(player, true);
            handler.handleMovePlayer(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(
                    pos.getX(), pos.getY(), pos.getZ(), true));
            player.attack(normal);
            float normalDamage = 100 - normal.getHealth();
            for (int i = 0; i < 30; i++) {
                player.doTick();
            }
            handler.handleMovePlayer(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(
                    pos.getX(), pos.getY() + 1.2, pos.getZ(), false));
            handler.handleMovePlayer(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(
                    pos.getX(), pos.getY() + 0.8, pos.getZ(), false));
            helper.assertTrue(player.fallDistance > 0 && !player.onGround(), "Dream movement must track falling state");
            player.attack(critical);
            float criticalDamage = 100 - critical.getHealth();
            helper.assertTrue(normalDamage > 0 && Math.abs(criticalDamage - normalDamage * 1.5) < 0.01,
                    "Dream sword jump attack must deal vanilla critical damage: " + normalDamage + " / " + criticalDamage);
        } finally {
            normal.discard();
            critical.discard();
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void boatsPlaceOnDreamTerrain(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos floor = helper.absolutePos(new BlockPos(3, 2, 3));
        var patches = DreamPatches.get(level);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            patches.setDreamState(level, pos, Blocks.STONE.defaultBlockState());
            for (int y = 1; y <= 2; y++) {
                level.setBlock(pos.above(y), Blocks.STONE.defaultBlockState(), 3);
                patches.setDreamState(level, pos.above(y), Blocks.AIR.defaultBlockState());
            }
        }
        player.setPos(floor.getX() + 0.5, floor.getY() + 2, floor.getZ() + 0.5);
        player.setXRot(90);
        DreamManager.setDreaming(player, true);
        try {
            for (var item : new net.minecraft.world.item.Item[] {net.minecraft.world.item.Items.OAK_BOAT,
                    net.minecraft.world.item.Items.OAK_CHEST_BOAT}) {
                ItemStack stack = new ItemStack(item, 2);
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack);
                var result = item.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
                helper.assertTrue(result.getResult().consumesAction(), "Boat item must succeed on dream-only floor");
                helper.assertTrue(stack.getCount() == 1, "Successful placement must consume exactly one boat");
                var boats = level.getEntitiesOfClass(Boat.class,
                        new net.minecraft.world.phys.AABB(floor).inflate(3));
                helper.assertTrue(!boats.isEmpty(), "Boat must actually spawn");
                for (Boat boat : boats) {
                    helper.assertTrue(Math.abs(boat.getY() - (floor.getY() + 1)) < 0.001,
                            "Boat must land on dream floor rather than hidden reality blocks");
                    for (int tick = 0; tick < 20; tick++) {
                        boat.tick();
                    }
                    helper.assertTrue(Math.abs(boat.getY() - (floor.getY() + 1)) < 0.001,
                            "Empty boat must remain supported by dream terrain until boarded");
                    boat.discard();
                }
            }
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dreamBoatWaterAndBlockedPlacement(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        BlockPos floor = helper.absolutePos(new BlockPos(3, 2, 3));
        var patches = DreamPatches.get(level);
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2))) {
            for (int y = 0; y < 4; y++) {
                level.setBlock(pos.above(y), Blocks.AIR.defaultBlockState(), 3);
                patches.setDreamState(level, pos.above(y), Blocks.AIR.defaultBlockState());
            }
            patches.setDreamState(level, pos, Blocks.WATER.defaultBlockState());
        }
        player.setPos(floor.getX() + 0.5, floor.getY() + 2, floor.getZ() + 0.5);
        player.setXRot(90);
        DreamManager.setDreaming(player, true);
        try {
            var item = net.minecraft.world.item.Items.OAK_BOAT;
            ItemStack stack = new ItemStack(item, 2);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack);
            var result = item.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
            helper.assertTrue(result.getResult().consumesAction() && stack.getCount() == 1,
                    "Boat must place on dream-only water");
            for (Boat boat : level.getEntitiesOfClass(Boat.class, new net.minecraft.world.phys.AABB(floor).inflate(3))) {
                double surface = boat.getY();
                for (int tick = 0; tick < 20; tick++) {
                    boat.tick();
                    var view = new DreamTerrainView(level);
                    var fluid = view.getFluidState(floor);
                    helper.assertTrue(Math.abs(boat.getY() - surface) < 0.01,
                            "Empty dream boat water tick " + tick + ": " + surface + " -> " + boat.getY()
                            + ", height " + fluid.getHeight(view, floor) + ", box " + boat.getBoundingBox()
                            + ", marked " + cc.sighs.dreamworld.spi.DreamPlatform.get().persistentData().get(boat));
                }
                boat.discard();
            }
            patches.setDreamState(level, floor, Blocks.STONE.defaultBlockState());
            patches.setDreamState(level, floor.offset(1, 1, 0), Blocks.STONE.defaultBlockState());
            result = item.use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
            helper.assertTrue(!result.getResult().consumesAction() && stack.getCount() == 1,
                    "Boat must not place through a neighbouring dream wall or consume an item on failure");
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tamedBlubsWalkWhileWildBlubsHop(GameTestHelper helper) {
        var level = helper.getLevel();
        ServerPlayer player = player(helper);
        var wild = DWObjects.BLUB.get().create(level);
        var pet = DWObjects.BLUB.get().create(level);
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(20, 0, 5))) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            for (int y = 1; y <= 4; y++) {
                level.setBlock(pos.above(y), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        wild.moveTo(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() + 0.5);
        pet.moveTo(floor.getX() + 0.5, floor.getY() + 1, floor.getZ() + 3.5);
        wild.setOnGround(true);
        pet.setOnGround(true);
        level.addFreshEntity(wild);
        level.addFreshEntity(pet);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(DWObjects.DREAM_TEA.get()));
        pet.mobInteract(player, net.minecraft.world.InteractionHand.MAIN_HAND);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        helper.assertTrue(pet.isTamed(), "Tea must tame the pet");
        helper.assertTrue(pet.getMoveControl().getClass() == net.minecraft.world.entity.ai.control.MoveControl.class,
                "Taming must immediately select continuous walking control");
        helper.assertTrue(wild.getMoveControl().getClass() != pet.getMoveControl().getClass(),
                "Wild Blubs must retain rabbit hopping control");
        double wildY = wild.getY();
        double petY = pet.getY();
        double petX = pet.getX();
        boolean hopped = false;
        try {
            for (int tick = 0; tick < 40; tick++) {
                wild.getMoveControl().setWantedPosition(petX + 15, wildY, wild.getZ(), 0.6);
                pet.getMoveControl().setWantedPosition(petX + 15, petY, pet.getZ(), 0.6);
                wild.tick();
                pet.tick();
                hopped |= wild.getY() > wildY + 0.05;
                helper.assertTrue(Math.abs(pet.getY() - petY) < 0.001,
                        "Tamed Blub must walk without hopping on flat ground");
            }
            helper.assertTrue(hopped, "Wild Blub must actually hop while moving");
            helper.assertTrue(pet.getX() > petX + 1, "Tamed Blub must actually advance while walking");
            CompoundTag saved = new CompoundTag();
            pet.saveWithoutId(saved);
            var restored = DWObjects.BLUB.get().create(level);
            restored.load(saved);
            helper.assertTrue(restored.isTamed()
                    && restored.getMoveControl().getClass() == net.minecraft.world.entity.ai.control.MoveControl.class,
                    "Reloaded pet must retain walking mode");
            restored.setTamed(false);
            helper.assertTrue(restored.getMoveControl().getClass() == wild.getMoveControl().getClass(),
                    "Returning to wild state must restore rabbit control");
            restored.discard();
        } finally {
            wild.discard();
            pet.discard();
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void blubOrdersSyncAndReload(GameTestHelper helper) {
        var level = helper.getLevel();
        var serverBlub = DWObjects.BLUB.get().create(level);
        var observerBlub = DWObjects.BLUB.get().create(level);
        serverBlub.setTamed(true);
        try {
            for (var order : cc.sighs.dreamworld.entity.BlubState.values()) {
                serverBlub.setState(order);
                var data = serverBlub.getEntityData().getNonDefaultValues();
                if (data != null) {
                    observerBlub.getEntityData().assignValues(data);
                }
                helper.assertTrue(observerBlub.getState() == order,
                        "Observer must receive the current order for animation selection");
                CompoundTag saved = new CompoundTag();
                serverBlub.saveWithoutId(saved);
                var restored = DWObjects.BLUB.get().create(level);
                restored.load(saved);
                helper.assertTrue(restored.getState() == order, "Reload must publish the saved order");
                restored.discard();
            }
            serverBlub.setState(cc.sighs.dreamworld.entity.BlubState.PATROL);
            observerBlub.getEntityData().assignValues(serverBlub.getEntityData().getNonDefaultValues());
            serverBlub.setState(cc.sighs.dreamworld.entity.BlubState.FOLLOW);
            observerBlub.getEntityData().assignValues(serverBlub.getEntityData().packDirty());
            helper.assertTrue(observerBlub.getState() == cc.sighs.dreamworld.entity.BlubState.FOLLOW,
                    "Returning to follow must sync even though it is the default order");
        } finally {
            serverBlub.discard();
            observerBlub.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void blubBabiesAndStoredContentsSync(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = DWObjects.BLUB.get().create(level);
        var second = DWObjects.BLUB.get().create(level);
        var observer = DWObjects.BLUB.get().create(level);
        var player = player(helper);
        first.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(DWObjects.DREAM_TEA.get()));
        first.mobInteract(player, net.minecraft.world.InteractionHand.MAIN_HAND);
        second.setTamed(true);
        var plainChild = (cc.sighs.dreamworld.entity.BlubEntity) first.getBreedOffspring(level, second);
        try {
            helper.assertTrue(plainChild.isBaby() && Math.abs(plainChild.getModelScale() - 0.5F) < 0.001,
                    "Newborn must immediately publish half-size model scale");
            helper.assertTrue(Math.abs(plainChild.getBbWidth() / first.getBbWidth() - 0.5F) < 0.001,
                    "Newborn hitbox must be half size, not adult or quarter size");
            plainChild.setAge(0);
            helper.assertTrue(Math.abs(plainChild.getModelScale() - 1.0F) < 0.001,
                    "Growing up must immediately restore adult scale");
            var cow = EntityType.COW.create(level);
            cow.setPose(net.minecraft.world.entity.Pose.SLEEPING);
            cow.setCustomName(Component.literal("Stored cow"));
            cow.setHealth(7);
            helper.assertTrue(first.swallow(cow), "Adult must swallow sleeping cow");
            var synced = first.getEntityData().getNonDefaultValues();
            observer.getEntityData().assignValues(synced);
            helper.assertTrue(observer.hasStoredMob() && !observer.getStoredMobRenderData().isEmpty(),
                    "Observer must receive actual mob render data, not just the stored flag");
            var preview = cc.sighs.dreamworld.client.BlubStoredPreviewAccess.create(observer, observer.getStoredMobRenderData());
            helper.assertTrue(preview instanceof net.minecraft.world.entity.animal.Cow
                    && ((net.minecraft.world.entity.LivingEntity) preview).getHealth() == 7,
                    "Synced preview data must reconstruct the swallowed mob with its properties");
            var otherCow = EntityType.COW.create(level);
            otherCow.setPose(net.minecraft.world.entity.Pose.SLEEPING);
            helper.assertTrue(second.swallow(otherCow), "Second adult must swallow the same species");
            var child = (cc.sighs.dreamworld.entity.BlubEntity) first.getBreedOffspring(level, second);
            helper.assertTrue(child.hasStoredMob() && !child.getStoredMobRenderData().isEmpty(),
                    "Baby inheriting a creature must publish contents too");
            helper.assertTrue(Math.abs(child.getModelScale() / first.getModelScale() - 0.5F) < 0.001,
                    "Inherited creature must not cancel the baby's half-size body");
            CompoundTag saved = new CompoundTag();
            child.saveWithoutId(saved);
            var restored = DWObjects.BLUB.get().create(level);
            restored.load(saved);
            helper.assertTrue(restored.isBaby() && restored.hasStoredMob()
                    && restored.getStoredMobRenderData().equals(child.getStoredMobRenderData()),
                    "Reload must restore baby size and stored render data");
            helper.assertTrue(first.releaseStored(player), "Owner must release the stored mob");
            observer.getEntityData().assignValues(first.getEntityData().packDirty());
            helper.assertTrue(!observer.hasStoredMob() && observer.getStoredMobRenderData().isEmpty(),
                    "Releasing must clear observer render contents");
            child.discard();
            restored.discard();
            preview.discard();
        } finally {
            plainChild.discard();
            first.discard();
            second.discard();
            observer.discard();
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void oversizedBlubsBreedAtTheirBodyEdges(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = DWObjects.BLUB.get().create(level);
        var second = DWObjects.BLUB.get().create(level);
        var small = DWObjects.BLUB.get().create(level);
        var base = helper.absolutePos(new BlockPos(1, 5, 1));
        try {
            for (var carrier : new cc.sighs.dreamworld.entity.BlubEntity[] {first, second}) {
                carrier.setTamed(true);
                var slime = EntityType.SLIME.create(level);
                slime.setSize(32, true);
                slime.setPose(net.minecraft.world.entity.Pose.SLEEPING);
                helper.assertTrue(carrier.swallow(slime), "Large sleeping creature must be swallowed");
                carrier.setNoAi(true);
            }
            first.setPos(base.getX(), base.getY(), base.getZ());
            double contact = (first.getBbWidth() + second.getBbWidth()) * 0.5D + 0.2D;
            second.setPos(base.getX() + contact + 2, base.getY(), base.getZ());
            level.addFreshEntity(first);
            level.addFreshEntity(second);
            first.setInLove(null);
            second.setInLove(null);
            var goal = new cc.sighs.dreamworld.entity.BlubBreedGoal(first);
            helper.assertTrue(goal.canUse(), "Body-based search must find a mate whose center is over eight blocks away");
            for (int tick = 0; tick < 60 && goal.canContinueToUse(); tick++) goal.tick();
            helper.assertTrue(first.isInLove() && second.isInLove(), "Separated large bodies must not breed remotely");
            goal.stop();
            second.setPos(base.getX() + contact, base.getY(), base.getZ());
            helper.assertTrue(first.distanceToSqr(second) > 64, "Regression must exercise the vanilla search and breeding distance limits");
            helper.assertTrue(goal.canUse(), "Touching oversized mates must be found");
            goal.tick();
            helper.assertTrue(first.isInLove() && second.isInLove(), "Body contact must not bypass courtship time");
            for (int tick = 0; tick < 60 && goal.canContinueToUse(); tick++) goal.tick();
            helper.assertTrue(!first.isInLove() && !second.isInLove() && first.getAge() > 0 && second.getAge() > 0,
                    "Oversized mates must complete breeding and enter cooldown without center overlap");
            var children = level.getEntitiesOfClass(cc.sighs.dreamworld.entity.BlubEntity.class,
                    first.getBoundingBox().inflate(32), cc.sighs.dreamworld.entity.BlubEntity::isBaby);
            helper.assertTrue(children.size() == 1 && children.getFirst().hasStoredMob(),
                    "Successful breeding must spawn exactly one baby inheriting the stored species");
            children.forEach(net.minecraft.world.entity.Entity::discard);
            goal.stop();
            first.setAge(0);
            second.setAge(0);
            first.setInLove(null);
            second.setInLove(null);
            helper.assertTrue(goal.canUse(), "Valid adult mate must be selected again");
            second.resetLove();
            helper.assertTrue(!goal.canContinueToUse(), "A mate leaving love mode must stop courtship");
            goal.stop();
            first.resetLove();
            helper.assertTrue(!goal.canUse(), "An animal not in love cannot breed");
            small.setPos(base.getX() - first.getBbWidth() * 0.5D - small.getBbWidth() * 0.5D - 0.2D,
                    base.getY(), base.getZ());
            level.addFreshEntity(small);
            first.setInLove(null);
            small.setInLove(null);
            helper.assertTrue(new cc.sighs.dreamworld.entity.BlubBreedGoal(small).canUse(),
                    "A small Blub must find a giant mate by its body even when the mate's center is outside the search radius");
            small.setAge(-24000);
            helper.assertTrue(!new cc.sighs.dreamworld.entity.BlubBreedGoal(small).canUse(), "Babies cannot start courtship");
        } finally {
            first.discard();
            second.discard();
            small.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void inheritedGiantBlubHitboxesMatchVisualScale(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = DWObjects.BLUB.get().create(level);
        var second = DWObjects.BLUB.get().create(level);
        var observer = DWObjects.BLUB.get().create(level);
        cc.sighs.dreamworld.entity.BlubEntity child = null;
        cc.sighs.dreamworld.entity.BlubEntity restored = null;
        try {
            for (var parent : new cc.sighs.dreamworld.entity.BlubEntity[] {first, second}) {
                var slime = EntityType.SLIME.create(level);
                slime.setSize(32, true);
                slime.setPose(net.minecraft.world.entity.Pose.SLEEPING);
                helper.assertTrue(parent.swallow(slime), "Giant parent must swallow its creature");
            }
            child = (cc.sighs.dreamworld.entity.BlubEntity) first.getBreedOffspring(level, second);
            helper.assertTrue(child.isBaby() && child.hasStoredMob(), "Baby must inherit the giant creature");
            assertBlubHitboxScale(helper, first);
            assertBlubHitboxScale(helper, child);
            var data = child.getEntityData().getNonDefaultValues();
            helper.assertTrue(data != null, "Inherited baby must publish synced dimensions");
            observer.setAge(child.getAge());
            observer.getEntityData().assignValues(data);
            helper.assertTrue(observer.isBaby() && observer.hasStoredMob(), "Observer must receive the inherited baby state");
            assertBlubHitboxScale(helper, observer);
            CompoundTag saved = new CompoundTag();
            child.saveWithoutId(saved);
            restored = DWObjects.BLUB.get().create(level);
            restored.load(saved);
            assertBlubHitboxScale(helper, restored);
            restored.setAge(0);
            assertBlubHitboxScale(helper, restored);
            helper.assertTrue(Math.abs(restored.getBbWidth() / child.getBbWidth() - 2) < 0.001,
                    "Growing up must double the giant baby's collision width");
            child.setAge(0);
            observer.setAge(child.getAge());
            observer.getEntityData().assignValues(child.getEntityData().packDirty());
            assertBlubHitboxScale(helper, observer);
        } finally {
            first.discard();
            second.discard();
            observer.discard();
            if (child != null) child.discard();
            if (restored != null) restored.discard();
        }
        helper.succeed();
    }

    private static void assertBlubHitboxScale(GameTestHelper helper, cc.sighs.dreamworld.entity.BlubEntity blub) {
        var base = blub.getType().getDimensions();
        helper.assertTrue(Math.abs(blub.getBbWidth() - base.width() * blub.getModelScale()) < 0.001,
                "Blub collision width must track its full visual scale, including inherited giant contents");
        helper.assertTrue(Math.abs(blub.getBbHeight() - base.height() * blub.getModelScale()) < 0.001,
                "Blub collision height must track its full visual scale, including inherited giant contents");
        helper.assertTrue(Math.abs(blub.getBoundingBox().getXsize() - blub.getBbWidth()) < 0.001
                        && Math.abs(blub.getBoundingBox().getYsize() - blub.getBbHeight()) < 0.001,
                "Actual collision bounds must refresh when scale data changes");
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var level = helper.getLevel();
        var profile = new com.mojang.authlib.GameProfile(UUID.randomUUID(), "dream-regression");
        ServerPlayer player = new ServerPlayer(level.getServer(), level, profile,
                net.minecraft.server.level.ClientInformation.createDefault());
        player.connection = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, profile).connection;
        return player;
    }
}
