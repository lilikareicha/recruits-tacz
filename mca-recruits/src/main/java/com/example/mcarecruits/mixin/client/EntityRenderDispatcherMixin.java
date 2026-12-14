package com.example.mcarecruits.mixin.client;

import com.example.mcarecruits.client.ClientLooks;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Recruits with an MCA look are drawn by the MCA renderer; every other recruit keeps Recruits' own. */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Inject(method = "getRenderer", at = @At("HEAD"), cancellable = true)
    @SuppressWarnings("unchecked")
    private <T extends Entity> void mcarecruits$useMcaRenderer(T entity, CallbackInfoReturnable<EntityRenderer<? super T>> cir) {
        EntityRenderer<?> renderer = ClientLooks.rendererFor(entity);
        if (renderer != null) {
            cir.setReturnValue((EntityRenderer<? super T>) renderer);
        }
    }
}
