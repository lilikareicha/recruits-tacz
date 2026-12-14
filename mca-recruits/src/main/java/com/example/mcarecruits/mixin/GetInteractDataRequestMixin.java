package com.example.mcarecruits.mixin;

import com.example.mcarecruits.McaInteractions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.conczin.mca.network.c2s.GetInteractDataRequest;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** When the interaction screen opens, it asks for family and relationship info (by entity id). */
@Mixin(GetInteractDataRequest.class)
public class GetInteractDataRequestMixin {
    @WrapOperation(method = "handleServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntity(I)Lnet/minecraft/world/entity/Entity;"))
    private Entity mcarecruits$useStandIn(Level level, int id, Operation<Entity> original, ServerPlayer player) {
        return McaInteractions.swap(original.call(level, id), player);
    }

    @Inject(method = "handleServer", at = @At("RETURN"))
    private void mcarecruits$saveRecruit(ServerPlayer player, CallbackInfo ci) {
        McaInteractions.saveAll();
    }
}
