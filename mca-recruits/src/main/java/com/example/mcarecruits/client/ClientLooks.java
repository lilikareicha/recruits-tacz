package com.example.mcarecruits.client;

import com.example.mcarecruits.LookPayload;
import com.example.mcarecruits.McaLook;
import com.example.mcarecruits.McaRecruits;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Client side store of recruit looks. For each recruit with a look, a hidden MCA villager that is
 * never added to the world holds the look, so MCA's own skin, face, clothing and hair layers can
 * draw it.
 */
public final class ClientLooks {
    private static final Map<UUID, CompoundTag> LOOKS = new HashMap<>();
    private static final Map<UUID, VillagerLike<?>> STAND_INS = new HashMap<>();
    private static final Set<UUID> FAILED = new HashSet<>();

    @Nullable
    static McaRecruitRenderer renderer;

    private ClientLooks() {
    }

    public static void receive(LookPayload payload) {
        UUID id = payload.recruit();
        FAILED.remove(id);
        if (payload.look().isEmpty()) {
            LOOKS.remove(id);
            STAND_INS.remove(id);
            return;
        }
        LOOKS.put(id, payload.look());

        // Update the existing stand-in in place, so an open MCA screen (interaction screen:
        // hearts, mood) shows the change right away.
        VillagerLike<?> standIn = STAND_INS.get(id);
        if (standIn != null) {
            try {
                standIn.readNbtForConversion(payload.look().copy());
            } catch (Exception e) {
                STAND_INS.remove(id);
            }
        }
    }

    /** The hidden MCA villager for this recruit, kept in step with its position and name. */
    @Nullable
    public static VillagerLike<?> interactionTarget(AbstractRecruitEntity recruit) {
        VillagerLike<?> villager = standInFor(recruit);
        if (villager instanceof Entity entity) {
            entity.moveTo(recruit.getX(), recruit.getY(), recruit.getZ(), recruit.getYRot(), recruit.getXRot());
            entity.setCustomName(recruit.getCustomName());
        }
        return villager;
    }

    static void clear() {
        LOOKS.clear();
        STAND_INS.clear();
        FAILED.clear();
    }

    public static boolean hasLook(AbstractRecruitEntity recruit) {
        return hasLook(recruit.getUUID());
    }

    public static boolean hasLook(UUID recruitId) {
        return LOOKS.containsKey(recruitId);
    }

    /** The recruit a hidden MCA villager stands in for, or null if it isn't one of ours. */
    @Nullable
    public static AbstractRecruitEntity recruitFor(Object villager) {
        if (!(villager instanceof Entity entity) || !STAND_INS.containsValue(villager)) return null;
        return entity.level().getEntity(entity.getId()) instanceof AbstractRecruitEntity recruit ? recruit : null;
    }

    /** The MCA renderer if this entity is a recruit with a working MCA look, otherwise null. */
    @Nullable
    public static McaRecruitRenderer rendererFor(Entity entity) {
        if (renderer != null && entity instanceof AbstractRecruitEntity recruit && standInFor(recruit) != null) {
            return renderer;
        }
        return null;
    }

    @Nullable
    static VillagerLike<?> standInFor(AbstractRecruitEntity recruit) {
        UUID id = recruit.getUUID();
        VillagerLike<?> standIn = STAND_INS.get(id);
        if (standIn != null) return standIn;

        CompoundTag look = LOOKS.get(id);
        if (look == null || FAILED.contains(id)) return null;

        try {
            VillagerLike<?> villager = McaLook.standIn(recruit.level(), look);
            if (villager instanceof Entity entity) {
                // Same UUID and entity id as the recruit, so MCA's screens address the recruit.
                entity.setUUID(recruit.getUUID());
                entity.setId(recruit.getId());
                entity.setCustomName(recruit.getCustomName());
                STAND_INS.put(id, villager);
                return villager;
            }
        } catch (Exception e) {
            McaRecruits.LOGGER.error("Could not build the MCA look for recruit {}", id, e);
        }
        FAILED.add(id);
        return null;
    }
}
