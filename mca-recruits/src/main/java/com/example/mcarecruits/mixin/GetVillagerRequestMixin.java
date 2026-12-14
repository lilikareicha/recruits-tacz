package com.example.mcarecruits.mixin;

import com.example.mcarecruits.McaEditing;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.network.c2s.GetVillagerRequest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** When MCA's editor asks for a recruit's data, answer with the data of its hidden MCA villager. */
@Mixin(GetVillagerRequest.class)
public class GetVillagerRequestMixin {
    @Inject(method = "getVillagerData", at = @At("HEAD"), cancellable = true)
    private static void mcarecruits$recruitData(Entity entity, CallbackInfoReturnable<CompoundTag> cir) {
        if (entity instanceof AbstractRecruitEntity recruit) {
            Entity standIn = McaEditing.standInFor(recruit);
            if (standIn != null) {
                cir.setReturnValue(GetVillagerRequest.getVillagerData(standIn));
            }
        }
    }
}
