package net.conczin.mca.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/** Compile-only outline of MCA's PlayerArmorExtendedModel. */
public class PlayerArmorExtendedModel<T extends LivingEntity> extends HumanoidModel<T> {
    public PlayerArmorExtendedModel(ModelPart root) {
        super(root);
    }
}
