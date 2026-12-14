package com.example.mcarecruits.mixin;

import com.example.mcarecruits.McaEditing;
import com.example.mcarecruits.McaLook;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.network.c2s.VillagerEditorSyncRequest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * When MCA's editor (or the Skin Library through it) saves changes for a recruit, MCA's own save
 * code runs on the recruit's hidden MCA villager, and the result goes back onto the recruit.
 * Profession, age, personality, traits and debug values (mood, hearts, infection) are ignored for recruits.
 */
@Mixin(VillagerEditorSyncRequest.class)
public abstract class VillagerEditorSyncRequestMixin {
    @Shadow
    public abstract String command();

    @Shadow
    public abstract UUID uuid();

    @Shadow
    public abstract CompoundTag data();

    @Shadow
    private void saveEntity(ServerPlayer player, Entity entity, CompoundTag patch) {
        throw new AssertionError("shadow");
    }

    @Inject(method = "handleServer", at = @At("HEAD"), cancellable = true)
    private void mcarecruits$editRecruit(ServerPlayer player, CallbackInfo ci) {
        Entity entity = player.serverLevel().getEntity(uuid());
        if (!(entity instanceof AbstractRecruitEntity recruit) || McaLook.get(recruit) == null) return;

        ci.cancel();
        if ("profession".equals(command())) return;

        CompoundTag patch = McaEditing.withoutLockedValues(data());
        McaEditing.edit(recruit, player, standIn -> saveEntity(player, standIn, patch));
    }
}
