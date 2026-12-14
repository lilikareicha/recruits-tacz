package com.example.mcarecruits.mixin;

import com.example.mcarecruits.FamilyLinks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.talhanation.recruits.VillagerEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Removes the MCA villager just before its recruit (which now has its UUID) is added to the world. */
@Mixin(VillagerEvents.class)
public class VillagerEventsMixin {
    @WrapOperation(
            method = {"createRecruit", "createNobleVillager", "createHiredRecruitFromVillager"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean mcarecruits$replaceVillager(Level level, Entity entity, Operation<Boolean> original) {
        if (entity instanceof AbstractRecruitEntity recruit) {
            FamilyLinks.beforeAdd(recruit);
        }
        return original.call(level, entity);
    }
}
