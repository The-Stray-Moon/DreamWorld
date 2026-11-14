package cc.sighs.dreamworld.boat;

import cc.sighs.dreamworld.dream.DreamEntities;
import cc.sighs.dreamworld.dream.DreamManager;
import cc.sighs.dreamworld.spi.DreamPlatform;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public final class DreamBoatPassengers {
    static final String DREAM_BOAT = "DreamWorldBoat";

    private DreamBoatPassengers() {
    }

    public static boolean isDrivenInDream(Entity entity) {
        return entity instanceof DreamTunnelBoat
                && DreamBoatGate.isDreamRider(entity.getControllingPassenger());
    }

    public static void tick(Entity boat) {
        if (boat instanceof DreamTunnelBoat tunnelBoat && tunnelBoat.inDreamTunnel()
                && !isDrivenInDream(boat)) {
            tunnelBoat.detachDreamTunnel();
        }
        boolean dreamRider = boat.getPassengers().stream()
                .anyMatch(rider -> rider instanceof ServerPlayer player && DreamManager.isDreaming(player));
        if (dreamRider) {
            DreamPlatform.get().persistentData().get(boat).putBoolean(DREAM_BOAT, true);
            for (Entity passenger : List.copyOf(boat.getPassengers())) {
                if (!(passenger instanceof Player) && !DreamEntities.isDreamOnly(passenger)) {
                    passenger.stopRiding();
                }
            }
        }
    }

    public static void markDreamBoat(Entity boat) {
        DreamPlatform.get().persistentData().get(boat).putBoolean(DREAM_BOAT, true);
    }

    public static boolean blocksRealPassenger(Entity boat, Entity passenger) {
        return (isDrivenInDream(boat) || DreamPlatform.get().persistentData().get(boat).contains(DREAM_BOAT))
                && !DreamEntities.isDreamOnly(passenger);
    }
}
