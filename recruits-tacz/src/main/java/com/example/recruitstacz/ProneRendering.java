package com.example.recruitstacz;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;

/** Tips a prone gunner onto its front. Client only. */
@EventBusSubscriber(modid = RecruitsTacz.MOD_ID, value = Dist.CLIENT)
public final class ProneRendering {

    private ProneRendering() {
    }

    public static boolean isProne(Object entity) {
        return entity instanceof AbstractRecruitEntity recruit
                && recruit.getPose() == Pose.SWIMMING && !recruit.isInWater();
    }

    // LOWEST so that anything cancelling the render has done so before we push.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (!isProne(entity)) return;

        // Turn off the vanilla swimming stroke for arms and legs.
        entity.swimAmount = 0;
        entity.swimAmountO = 0;

        float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(0.0F, 0.2F, -0.9F);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    @SubscribeEvent
    public static void after(RenderLivingEvent.Post<?, ?> event) {
        if (isProne(event.getEntity())) event.getPoseStack().popPose();
    }

    // The name tag would be drawn tipped over, so hide it while prone.
    @SubscribeEvent
    public static void nameTag(RenderNameTagEvent event) {
        if (isProne(event.getEntity())) event.setCanRender(TriState.FALSE);
    }
}
