package net.conczin.mca.server.world.data;

import net.minecraft.server.level.ServerLevel;

import java.util.Optional;
import java.util.UUID;

/** Compile-only outline of MCA's FamilyTree. */
public class FamilyTree {
    public static FamilyTree get(ServerLevel world) {
        throw new UnsupportedOperationException("stub");
    }

    public Optional<FamilyTreeNode> getOrEmpty(UUID id) {
        throw new UnsupportedOperationException("stub");
    }
}
