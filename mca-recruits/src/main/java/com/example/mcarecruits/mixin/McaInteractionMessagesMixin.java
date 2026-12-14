package com.example.mcarecruits.mixin;

import com.example.mcarecruits.McaInteractions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.conczin.mca.network.c2s.InteractionCloseRequest;
import net.conczin.mca.network.c2s.InteractionDialogueInitMessage;
import net.conczin.mca.network.c2s.InteractionDialogueMessage;
import net.conczin.mca.network.c2s.InteractionVillagerMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * MCA's interaction messages (buttons, starting a conversation, choosing an answer, closing) find
 * the villager by UUID. For an MCA recruit they get its hidden MCA villager; afterwards changes are
 * saved back onto the recruit.
 */
@Mixin({InteractionVillagerMessage.class, InteractionDialogueInitMessage.class,
        InteractionDialogueMessage.class, InteractionCloseRequest.class})
public class McaInteractionMessagesMixin {
    @WrapOperation(method = "handleServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getEntity(Ljava/util/UUID;)Lnet/minecraft/world/entity/Entity;"))
    private Entity mcarecruits$useStandIn(ServerLevel level, UUID id, Operation<Entity> original, ServerPlayer player) {
        return McaInteractions.swap(original.call(level, id), player);
    }

    @Inject(method = "handleServer", at = @At("RETURN"))
    private void mcarecruits$saveRecruit(ServerPlayer player, CallbackInfo ci) {
        McaInteractions.saveAll();
    }
}
