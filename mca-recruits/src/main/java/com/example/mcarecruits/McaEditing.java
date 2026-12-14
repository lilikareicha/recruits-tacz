package com.example.mcarecruits;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Lets MCA's own villager editor (and the Skin Library it opens) work on recruits. MCA's editor
 * code runs unchanged on a hidden MCA villager that has the recruit's look, UUID and name; the
 * result is then copied back onto the recruit. Because MCA's own code reads and writes the data,
 * this keeps working when MCA changes its editor data format between versions.
 */
public final class McaEditing {
    private static final double MAX_DISTANCE_SQR = 32 * 32;

    /**
     * Editor data players can't change on recruits (config lockedEditorFields; by default age,
     * personality, traits and the debug values). Removed at top level and nested (older MCA).
     */
    private static List<String> lockedKeys() {
        try {
            return List.copyOf(Config.LOCKED_EDITOR_FIELDS.get());
        } catch (IllegalStateException notLoaded) {
            return List.of("Age", "AgeState", "Personality", "Traits", "Mood", "Memories", "InfectionProgress");
        }
    }
    private static final String MCA_DATA_KEY = "MCAData";

    private McaEditing() {
    }

    /** A hidden MCA villager standing in for this recruit, or null if the recruit has no MCA look. */
    @Nullable
    public static Entity standInFor(AbstractRecruitEntity recruit) {
        CompoundTag look = McaLook.get(recruit);
        if (look == null) return null;
        VillagerLike<?> villager = McaLook.standIn(recruit.level(), look);
        if (!(villager instanceof Entity entity)) return null;

        // Same UUID: MCA's editor reads and writes this recruit's own family tree entry.
        entity.setUUID(recruit.getUUID());
        entity.setCustomName(recruit.getCustomName());
        entity.moveTo(recruit.getX(), recruit.getY(), recruit.getZ(), recruit.getYRot(), recruit.getXRot());
        return entity;
    }

    /** A copy of the editor data without the locked values, so the editor can't change them. */
    public static CompoundTag withoutLockedValues(CompoundTag data) {
        CompoundTag patch = data.copy();
        List<String> locked = lockedKeys();
        for (String key : locked) {
            patch.remove(key);
        }
        if (patch.contains(MCA_DATA_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag mcaData = patch.getCompound(MCA_DATA_KEY);
            for (String key : locked) {
                mcaData.remove(key);
            }
        }
        return patch;
    }

    /** The owner, or an operator, nearby. */
    public static boolean canEdit(ServerPlayer player, AbstractRecruitEntity recruit) {
        return Config.get(Config.APPEARANCE_EDITING)
                && player.distanceToSqr(recruit) <= MAX_DISTANCE_SQR
                && (player.getUUID().equals(recruit.getOwnerUUID()) || player.hasPermissions(2));
    }

    /**
     * Runs MCA's save on the stand-in, then keeps the result on the recruit and shows it to
     * everyone nearby.
     */
    public static void edit(AbstractRecruitEntity recruit, ServerPlayer player, Consumer<Entity> mcaSave) {
        if (!canEdit(player, recruit)) return;
        try {
            CompoundTag oldLook = McaLook.get(recruit);
            Entity standIn = standInFor(recruit);
            if (oldLook == null || standIn == null) return;

            mcaSave.accept(standIn);

            CompoundTag newLook = ((VillagerLike<?>) standIn).toNbtForConversion();
            // Belt and braces: whatever the editor sent, the locked values stay as they were.
            for (String key : lockedKeys()) {
                if (oldLook.contains(key)) {
                    newLook.put(key, oldLook.get(key).copy());
                }
            }
            McaLook.set(recruit, newLook);

            Component name = standIn.getCustomName();
            if (name != null && !name.getString().isBlank() && !Objects.equals(name, recruit.getCustomName())) {
                recruit.setCustomName(name);
            }

            PacketDistributor.sendToPlayersTrackingEntity(recruit, new LookPayload(recruit.getUUID(), newLook));
        } catch (Exception e) {
            McaRecruits.LOGGER.error("Could not save MCA editor changes for recruit {}", recruit.getUUID(), e);
        }
    }
}
