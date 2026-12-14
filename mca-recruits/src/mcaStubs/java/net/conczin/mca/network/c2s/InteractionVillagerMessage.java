package net.conczin.mca.network.c2s;

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Compile-only outline of MCA's InteractionVillagerMessage. */
public record InteractionVillagerMessage(String command, UUID villagerUUID) {
    public void handleServer(ServerPlayer player) {
        throw new UnsupportedOperationException("stub");
    }
}
