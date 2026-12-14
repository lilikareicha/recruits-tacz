package com.example.mcarecruits.mixin.client;

import com.example.mcarecruits.Config;
import com.example.mcarecruits.client.ClientLooks;
import net.conczin.mca.client.gui.VillagerEditorScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;
import java.util.UUID;

/**
 * On a recruit, MCA's editor hides the pages whose values are locked (config lockedEditorFields):
 * personality, traits, and debug (mood, hearts, infection). The server ignores those values too.
 */
@Mixin(VillagerEditorScreen.class)
public class VillagerEditorScreenMixin {
    @Shadow
    @Final
    UUID villagerUUID;

    @Unique
    private static boolean mcarecruits$isLockedPage(String page) {
        return switch (page) {
            case "personality" -> Config.isLocked("Personality");
            case "traits" -> Config.isLocked("Traits");
            case "debug" -> Config.isLocked("Mood") || Config.isLocked("Memories") || Config.isLocked("InfectionProgress");
            default -> false;
        };
    }

    @Inject(method = "getPages", at = @At("RETURN"), cancellable = true)
    private void mcarecruits$appearanceOnly(CallbackInfoReturnable<String[]> cir) {
        if (villagerUUID != null && ClientLooks.hasLook(villagerUUID)) {
            cir.setReturnValue(Arrays.stream(cir.getReturnValue())
                    .filter(page -> !mcarecruits$isLockedPage(page))
                    .toArray(String[]::new));
        }
    }
}
