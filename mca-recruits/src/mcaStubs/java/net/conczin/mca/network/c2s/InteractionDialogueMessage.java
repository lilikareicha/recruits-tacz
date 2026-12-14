package net.conczin.mca.network.c2s;

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Compile-only outline of MCA's InteractionDialogueMessage. */
public record InteractionDialogueMessage(UUID villagerUUID, String question, String answer) {
    public void handleServer(ServerPlayer player) {
        throw new UnsupportedOperationException("stub");
    }
}
