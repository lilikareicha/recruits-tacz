package com.example.mcarecruits.client;

import com.example.mcarecruits.Config;
import com.example.mcarecruits.McaRecruits;
import com.mojang.blaze3d.vertex.PoseStack;
import com.talhanation.recruits.client.gui.faction.FactionEditScreen;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.client.model.PlayerEntityExtendedModel;
import net.conczin.mca.client.model.VillagerEntityModelMCA;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

import java.awt.Color;
import java.util.List;

/**
 * A sash and an armband in the faction's unit colour (Recruits' own colour list), so MCA recruits
 * can be told apart in a fight. Worn just over the clothes, or over the chestplate when there is one.
 */
public class TeamColorLayer extends RenderLayer<AbstractRecruitEntity, PlayerEntityExtendedModel<AbstractRecruitEntity>> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(McaRecruits.MOD_ID, "textures/entity/team_sash.png");

    private final PlayerEntityExtendedModel<AbstractRecruitEntity> overClothes;
    private final PlayerEntityExtendedModel<AbstractRecruitEntity> overArmor;

    public TeamColorLayer(RenderLayerParent<AbstractRecruitEntity, PlayerEntityExtendedModel<AbstractRecruitEntity>> parent) {
        super(parent);
        this.overClothes = model(0.09F);
        this.overArmor = model(1.05F);
    }

    private static PlayerEntityExtendedModel<AbstractRecruitEntity> model(float size) {
        return new PlayerEntityExtendedModel<>(LayerDefinition.create(
                VillagerEntityModelMCA.bodyData(new CubeDeformation(size)), 64, 64).bakeRoot());
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, AbstractRecruitEntity recruit,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (recruit.isInvisible() || recruit.getTeam() == null || !showTeamColors()) return;

        List<Color> colors = FactionEditScreen.unitColors;
        int index = recruit.getColor();
        if (index < 0 || index >= colors.size()) return;
        int argb = 0xFF000000 | (colors.get(index).getRGB() & 0xFFFFFF);

        PlayerEntityExtendedModel<AbstractRecruitEntity> model =
                recruit.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? overClothes : overArmor;
        getParentModel().copyPropertiesTo(model);
        model.setAllVisible(true);
        model.head.visible = false;
        model.hat.visible = false;
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                OverlayTexture.NO_OVERLAY, argb);
    }

    private static boolean showTeamColors() {
        try {
            return Config.TEAM_COLORS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
