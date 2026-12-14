package com.example.mcarecruits.mixin;

import com.example.mcarecruits.FamilyLinks;
import com.example.mcarecruits.McaLook;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every way Recruits turns a villager into a recruit (work table, noble hire, noble villager)
 * calls applyVariantFromVillager before the recruit is hired or added to the world. That is where
 * the MCA look is copied and the recruit takes over the villager's identity.
 */
@Mixin(AbstractRecruitEntity.class)
public class AbstractRecruitEntityMixin {
    @Inject(method = "applyVariantFromVillager", at = @At("RETURN"))
    private static void mcarecruits$keepMcaVillager(AbstractRecruitEntity recruit, Villager villager, CallbackInfo ci) {
        McaLook.copyFromVillager(recruit, villager);
        FamilyLinks.takeOverIdentity(recruit, villager);
    }
}
