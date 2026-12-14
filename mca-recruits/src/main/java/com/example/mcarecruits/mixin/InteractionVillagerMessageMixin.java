package com.example.mcarecruits.mixin;

import com.example.mcarecruits.McaInteractions;
import net.conczin.mca.network.c2s.InteractionVillagerMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/** Blocks MCA interaction buttons that would move or control a recruit; Recruits' commands do that. */
@Mixin(InteractionVillagerMessage.class)
public abstract class InteractionVillagerMessageMixin {
    @Shadow
    public abstract String command();

    @Shadow
    public abstract UUID villagerUUID();

    @Inject(method = "handleServer", at = @At("HEAD"), cancellable = true)
    private void mcarecruits$blockControlCommands(ServerPlayer player, CallbackInfo ci) {
        if (!McaInteractions.isAllowed(command())
                && McaInteractions.isMcaRecruit(player.serverLevel().getEntity(villagerUUID()))) {
            ci.cancel();
            player.displayClientMessage(Component.translatable("mcarecruits.interact.use_recruit_commands"), true);
        }
    }
}
