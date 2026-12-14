package net.conczin.mca.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.MobSpawnType;

/** Compile-only outline of MCA's VillagerLike. Only the methods MCA Recruits calls. */
public interface VillagerLike<E> {
    default CompoundTag toNbtForConversion() {
        throw new UnsupportedOperationException("stub");
    }

    default void readNbtForConversion(CompoundTag input) {
        throw new UnsupportedOperationException("stub");
    }

    default void initialize(MobSpawnType spawnReason) {
        throw new UnsupportedOperationException("stub");
    }

    default float getRawHorizontalScaleFactor() {
        throw new UnsupportedOperationException("stub");
    }

    default MutableComponent getProfessionText() {
        throw new UnsupportedOperationException("stub");
    }

    default float getRawVerticalScaleFactor() {
        throw new UnsupportedOperationException("stub");
    }
}
