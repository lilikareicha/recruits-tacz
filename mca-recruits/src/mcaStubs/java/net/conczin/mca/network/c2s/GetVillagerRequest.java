package net.conczin.mca.network.c2s;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/** Compile-only outline of MCA's GetVillagerRequest (the editor asks the server for a villager's data). */
public record GetVillagerRequest(UUID id) {
    public static CompoundTag getVillagerData(Entity e) {
        throw new UnsupportedOperationException("stub");
    }
}
