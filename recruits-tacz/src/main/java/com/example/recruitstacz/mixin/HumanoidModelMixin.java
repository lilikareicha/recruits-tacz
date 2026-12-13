package com.example.recruitstacz.mixin;

import com.example.recruitstacz.ProneRendering;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Poses a prone gunner's limbs. The whole model is tipped forward by ProneRendering, so here
 * "up" for a limb means forward along the ground. Priority 1500 runs after TaCZ's gun pose.
 */
@Mixin(value = HumanoidModel.class, priority = 1500)
public class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart hat;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void recruitstacz$pronePose(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                        float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!ProneRendering.isProne(entity)) return;

        body.xRot = 0;
        body.yRot = 0;
        body.zRot = 0;

        // Head lifted to look down the sights instead of into the dirt.
        head.xRot = -1.35F + headPitch * Mth.DEG_TO_RAD;
        head.yRot = 0;
        head.zRot = 0;
        hat.copyFrom(head);

        // Both arms reach forward; the left crosses over to support the barrel.
        float breathing = Mth.sin(ageInTicks * 0.08F) * 0.02F;
        rightArm.x = -5.0F;
        rightArm.z = 0;
        rightArm.xRot = -3.0F + breathing;
        rightArm.yRot = 0;
        rightArm.zRot = 0.25F;
        leftArm.x = 5.0F;
        leftArm.z = 0;
        leftArm.xRot = -2.95F + breathing;
        leftArm.yRot = 0;
        leftArm.zRot = -0.6F;

        // Legs out behind, slightly apart.
        rightLeg.xRot = -0.08F;
        rightLeg.yRot = 0;
        rightLeg.zRot = 0.22F;
        leftLeg.xRot = -0.08F;
        leftLeg.yRot = 0;
        leftLeg.zRot = -0.22F;
    }
}
