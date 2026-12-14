package com.example.mcarecruits.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.talhanation.recruits.compat.musketmod.IWeapon;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.entities.CrossBowmanEntity;
import net.conczin.mca.MCAClient;
import net.conczin.mca.client.model.PlayerArmorExtendedModel;
import net.conczin.mca.client.model.PlayerEntityExtendedModel;
import net.conczin.mca.client.model.VillagerEntityModelMCA;
import net.conczin.mca.client.render.layer.ClothingLayer;
import net.conczin.mca.client.render.layer.FaceLayer;
import net.conczin.mca.client.render.layer.HairLayer;
import net.conczin.mca.client.render.layer.SkinLayer;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a recruit the way MCA draws a villager, built like MCA's own villager-style player
 * renderer: an invisible animation model, then MCA's skin, face, clothing and hair layers on top.
 * Armour, held items (including TaCZ guns) and head items work as on any humanoid.
 */
public class McaRecruitRenderer extends HumanoidMobRenderer<AbstractRecruitEntity, PlayerEntityExtendedModel<AbstractRecruitEntity>> {
    private static final ResourceLocation UNUSED_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("recruits", "textures/entity/human/human_0.png");

    public McaRecruitRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerEntityExtendedModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);

        // MCA's armour models, which have room for the chest on female villagers.
        addLayer(new HumanoidArmorLayer<AbstractRecruitEntity, PlayerEntityExtendedModel<AbstractRecruitEntity>, HumanoidModel<AbstractRecruitEntity>>(
                this, armorModel(0.5F), armorModel(1.0F), ctx.getModelManager()));

        // Same layers, sizes and order as MCA uses for villagers.
        layers.add(0, new SkinLayer<>(this, visibleModel(VillagerEntityModelMCA.bodyData(CubeDeformation.NONE))));
        addLayer(new FaceLayer<>(this, visibleModel(VillagerEntityModelMCA.bodyData(new CubeDeformation(0.01F))), "normal"));
        addLayer(new ClothingLayer<>(this, visibleModel(VillagerEntityModelMCA.bodyData(new CubeDeformation(0.0625F))), "normal"));
        addLayer(new HairLayer<>(this, visibleModel(VillagerEntityModelMCA.hairData(new CubeDeformation(0.125F)))));

        // Faction colour sash and armband, over clothes or armour.
        addLayer(new TeamColorLayer(this));
    }

    private static PlayerEntityExtendedModel<AbstractRecruitEntity> visibleModel(MeshDefinition mesh) {
        return new PlayerEntityExtendedModel<>(LayerDefinition.create(mesh, 64, 64).bakeRoot());
    }

    private static HumanoidModel<AbstractRecruitEntity> armorModel(float size) {
        return new PlayerArmorExtendedModel<>(LayerDefinition.create(
                VillagerEntityModelMCA.armorData(new CubeDeformation(size)), 64, 32).bakeRoot());
    }

    @Override
    public void render(AbstractRecruitEntity recruit, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        VillagerLike<?> look = ClientLooks.standInFor(recruit);
        if (look == null) return;

        // MCA's layers look up the villager data for non-villager entities by UUID in this map
        // (that is how MCA draws players). The entry only exists while this recruit is drawn.
        MCAClient.playerData.put(recruit.getUUID(), look);
        try {
            setArmPoses(recruit);
            super.render(recruit, yaw, partialTick, poseStack, buffer, light);
        } finally {
            MCAClient.playerData.remove(recruit.getUUID());
        }
    }

    @Override
    protected void scale(AbstractRecruitEntity recruit, PoseStack poseStack, float partialTick) {
        VillagerLike<?> look = ClientLooks.standInFor(recruit);
        if (look == null) return;
        float width = look.getRawHorizontalScaleFactor();
        poseStack.scale(width, look.getRawVerticalScaleFactor(), width);
    }

    /** The body itself is drawn by MCA's skin layer, which tints it with the skin colour. */
    @Nullable
    @Override
    protected RenderType getRenderType(AbstractRecruitEntity recruit, boolean bodyVisible, boolean translucent, boolean glowing) {
        return null;
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractRecruitEntity recruit) {
        return UNUSED_TEXTURE;
    }

    // Arm poses copied from Recruits' RecruitHumanRenderer so bows, crossbows, shields and guns look the same.
    private void setArmPoses(AbstractRecruitEntity recruit) {
        HumanoidModel<AbstractRecruitEntity> model = getModel();
        model.setAllVisible(true);
        model.crouching = recruit.isCrouching();

        HumanoidModel.ArmPose main = armPose(recruit, InteractionHand.MAIN_HAND);
        HumanoidModel.ArmPose off = armPose(recruit, InteractionHand.OFF_HAND);
        if (main.isTwoHanded()) {
            off = recruit.getOffhandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
        }
        if (recruit.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = main;
            model.leftArmPose = off;
        } else {
            model.rightArmPose = off;
            model.leftArmPose = main;
        }
    }

    private static HumanoidModel.ArmPose armPose(AbstractRecruitEntity recruit, InteractionHand hand) {
        ItemStack stack = recruit.getItemInHand(hand);
        if (stack.isEmpty()) return HumanoidModel.ArmPose.EMPTY;

        boolean musket = IWeapon.isMusketModWeapon(stack) && recruit instanceof CrossBowmanEntity && recruit.isAggressive();
        if (recruit.getUsedItemHand() == hand && recruit.getUseItemRemainingTicks() > 0) {
            UseAnim anim = stack.getUseAnimation();
            if (anim == UseAnim.BLOCK) return HumanoidModel.ArmPose.BLOCK;
            if (anim == UseAnim.BOW) return HumanoidModel.ArmPose.BOW_AND_ARROW;
            if (anim == UseAnim.SPEAR) return HumanoidModel.ArmPose.THROW_SPEAR;
            if (anim == UseAnim.CROSSBOW || musket) return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
            if (anim == UseAnim.SPYGLASS) return HumanoidModel.ArmPose.SPYGLASS;
        } else if (!recruit.swinging && stack.is(Items.CROSSBOW) && CrossbowItem.isCharged(stack) || musket) {
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }

        HumanoidModel.ArmPose itemPose = IClientItemExtensions.of(stack).getArmPose(recruit, hand, stack);
        return itemPose != null ? itemPose : HumanoidModel.ArmPose.ITEM;
    }
}
