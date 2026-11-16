package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.DWObjects;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class BrewingClientSmoke {
    private static boolean opened;
    private static boolean running;
    private static volatile boolean passed;
    private static volatile Throwable failure;

    public static boolean hasPassed() {
        return passed;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (failure != null) throw new AssertionError("Brewing runtime regression failed", failure);
        if (passed) {
            if (!Boolean.getBoolean("dreamworld.brewingQaKeepRunning")) mc.stop();
            return;
        }
        if (!opened && mc.level == null && mc.screen != null && mc.getOverlay() == null) {
            opened = true;
            String world = System.getProperty("dreamworld.brewingQaWorld", "DreamWorld-Brewing-QA");
            if (Files.exists(Path.of("saves", world, "level.dat"))) {
                mc.createWorldOpenFlows().openWorld(world, () -> {
                    throw new AssertionError("Could not open brewing QA save");
                });
            } else {
                mc.createWorldOpenFlows().createFreshLevel(world,
                        new LevelSettings(world, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                                new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(42, false, false), WorldPresets::createNormalWorldDimensions, mc.screen);
            }
            return;
        }
        if (running || mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
        running = true;
        var server = mc.getSingleplayerServer();
        var playerId = mc.player.getUUID();
        BlockPos pos = mc.player.blockPosition().offset(2, 0, 2).immutable();
        server.execute(() -> {
            try {
                var level = server.overworld();
                var player = server.getPlayerList().getPlayer(playerId);
                level.setBlockAndUpdate(pos, Blocks.BREWING_STAND.defaultBlockState());
                var stand = (BrewingStandBlockEntity) level.getBlockEntity(pos);
                require(stand != null, "Brewing stand must exist in the loaded world");
                var menu = new BrewingStandMenu(1, player.getInventory(), stand, new SimpleContainerData(2));
                var powder = new ItemStack(DWObjects.DREAM_POWDER.get(), 2);
                var bottle = new ItemStack(Items.GLASS_BOTTLE);
                var brewing = level.potionBrewing();
                require(brewing.isIngredient(powder), "Dream powder must be a brewing ingredient");
                require(brewing.hasMix(bottle, powder), "Glass bottle and dream powder must form a recipe");
                require(brewing.mix(powder, bottle).is(DWObjects.DREAM_TEA.get()), "Direct recipe must yield tea");
                require(!brewing.hasMix(bottle, new ItemStack(Items.DIRT)), "Unrelated ingredients must remain invalid");
                require(brewing.mix(new ItemStack(Items.DIRT), bottle).is(Items.GLASS_BOTTLE), "Invalid recipe must preserve bottle");
                require(menu.getSlot(3).mayPlace(powder) && stand.canPlaceItem(3, powder),
                        "Menu and automation must accept dream powder");
                for (int slot = 0; slot < 3; slot++) {
                    require(menu.getSlot(slot).mayPlace(bottle) && stand.canPlaceItem(slot, bottle),
                            "Menu and automation must accept glass bottles");
                    stand.setItem(slot, bottle.copy());
                }
                stand.setItem(3, powder);
                stand.setItem(4, new ItemStack(Items.BLAZE_POWDER));
                for (int tick = 0; tick < 402; tick++) {
                    BrewingStandBlockEntity.serverTick(level, pos, level.getBlockState(pos), stand);
                }
                for (int slot = 0; slot < 3; slot++) {
                    require(stand.getItem(slot).is(DWObjects.DREAM_TEA.get()) && stand.getItem(slot).getCount() == 1,
                            "Full brewing cycle must produce three individual teas");
                }
                require(stand.getItem(3).is(DWObjects.DREAM_POWDER.get()) && stand.getItem(3).getCount() == 1,
                        "A brewing cycle must consume exactly one dream powder");
                require(stand.getItem(4).isEmpty(), "Brewing must consume blaze powder fuel");
                var water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
                var wart = new ItemStack(Items.NETHER_WART);
                require(brewing.hasMix(water, wart), "Vanilla recipe detection must remain intact");
                var awkward = brewing.mix(wart, water).get(DataComponents.POTION_CONTENTS);
                require(awkward != null && awkward.is(Potions.AWKWARD), "Vanilla brewing result must remain intact");
                menu.removed(player);
                level.removeBlock(pos, false);
                System.out.println("FABRIC_BREWING_SMOKE_PASSED: entered world, slots and automation accepted bottles/powder, full stand brewed three teas with correct consumption, vanilla recipe preserved");
                passed = true;
            } catch (Throwable error) {
                failure = error;
            }
        });
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
