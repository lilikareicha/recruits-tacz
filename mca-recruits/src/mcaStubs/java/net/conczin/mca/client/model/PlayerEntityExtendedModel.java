package net.conczin.mca.client.model;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/** Compile-only outline of MCA's PlayerEntityExtendedModel. */
public class PlayerEntityExtendedModel<T extends LivingEntity> extends PlayerModel<T> {
    public PlayerEntityExtendedModel(ModelPart root) {
        super(root, false);
    }
}
