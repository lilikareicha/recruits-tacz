package com.example.mcarecruits.mixin.client;

import com.example.mcarecruits.client.ClientLooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.client.gui.InteractScreen;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The interaction screen shows the villager's profession ("Jobless" for a recruit). For a recruit
 * it shows the recruit type instead: Recruit, Bowman, Crossbowman, Shieldman, Horseman...
 */
@Mixin(InteractScreen.class)
public class InteractScreenMixin {
    @WrapOperation(method = "drawTextPopups", at = @At(value = "INVOKE",
            target = "Lnet/conczin/mca/entity/VillagerLike;getProfessionText()Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent mcarecruits$recruitType(VillagerLike<?> villager, Operation<MutableComponent> original) {
        AbstractRecruitEntity recruit = ClientLooks.recruitFor(villager);
        if (recruit != null) {
            return recruit.getType().getDescription().copy();
        }
        return original.call(villager);
    }
}
