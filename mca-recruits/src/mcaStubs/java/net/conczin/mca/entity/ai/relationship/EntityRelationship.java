package net.conczin.mca.entity.ai.relationship;

import net.conczin.mca.server.world.data.FamilyTreeNode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

import java.util.UUID;

/** Compile-only outline of MCA's EntityRelationship (its three abstract methods and onTragedy). */
public interface EntityRelationship {
    ServerLevel getWorld();

    UUID getUUID();

    FamilyTreeNode getFamilyEntry();

    default void onTragedy(DamageSource cause, BlockPos burialSite, RelationshipType type, Entity victim) {
        throw new UnsupportedOperationException("stub");
    }
}
