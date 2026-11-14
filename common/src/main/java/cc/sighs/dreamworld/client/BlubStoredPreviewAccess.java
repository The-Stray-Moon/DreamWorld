package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.entity.BlubEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class BlubStoredPreviewAccess {
    private BlubStoredPreviewAccess() {
    }

    public static Entity create(BlubEntity blub, CompoundTag data) {
        EntityType<?> type = EntityType.byString(data.getString("id")).orElse(null);
        Entity entity = type == null ? null : type.create(blub.getWorld());
        if (entity != null) {
            CompoundTag copy = data.copy();
            copy.remove("Passengers");
            copy.remove("SleepingX");
            copy.remove("SleepingY");
            copy.remove("SleepingZ");
            entity.load(copy);
        }
        return entity;
    }
}
