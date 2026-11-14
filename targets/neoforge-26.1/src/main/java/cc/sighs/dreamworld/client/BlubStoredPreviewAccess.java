package cc.sighs.dreamworld.client;

import cc.sighs.dreamworld.entity.BlubEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueInput;

public final class BlubStoredPreviewAccess {
    private BlubStoredPreviewAccess() {
    }

    public static Entity create(BlubEntity blub, CompoundTag data) {
        EntityType<?> type = EntityType.byString(data.getStringOr("id", "")).orElse(null);
        Entity entity = type == null ? null : type.create(blub.getWorld(), EntitySpawnReason.LOAD);
        if (entity != null) {
            CompoundTag copy = data.copy();
            copy.remove("Passengers");
            copy.remove("SleepingX");
            copy.remove("SleepingY");
            copy.remove("SleepingZ");
            entity.load(TagValueInput.create(ProblemReporter.DISCARDING, blub.getWorld().registryAccess(), copy));
        }
        return entity;
    }
}
