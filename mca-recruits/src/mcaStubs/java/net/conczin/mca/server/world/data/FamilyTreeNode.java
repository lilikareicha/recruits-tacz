package net.conczin.mca.server.world.data;

import net.conczin.mca.entity.ai.relationship.RelationshipState;

import java.util.Set;
import java.util.UUID;

/** Compile-only outline of MCA's FamilyTreeNode. */
public final class FamilyTreeNode {
    public void setDeceased(boolean deceased) {
        throw new UnsupportedOperationException("stub");
    }

    public String getName() {
        throw new UnsupportedOperationException("stub");
    }

    public void setName(String name) {
        throw new UnsupportedOperationException("stub");
    }

    public boolean isPlayer() {
        throw new UnsupportedOperationException("stub");
    }

    public UUID father() {
        throw new UnsupportedOperationException("stub");
    }

    public UUID mother() {
        throw new UnsupportedOperationException("stub");
    }

    public UUID partner() {
        throw new UnsupportedOperationException("stub");
    }

    public RelationshipState getRelationshipState() {
        throw new UnsupportedOperationException("stub");
    }

    public void setRelationshipState(RelationshipState relationshipState) {
        throw new UnsupportedOperationException("stub");
    }

    public Set<UUID> children() {
        throw new UnsupportedOperationException("stub");
    }

    public Set<UUID> siblings() {
        throw new UnsupportedOperationException("stub");
    }
}
