package net.conczin.mca.network.c2s;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Compile-only outline of MCA's VillagerEditorSyncRequest (the editor saves a villager's data). */
public record VillagerEditorSyncRequest(String command, UUID uuid, CompoundTag data) {
    public void handleServer(ServerPlayer player) {
        throw new UnsupportedOperationException("stub");
    }
}
