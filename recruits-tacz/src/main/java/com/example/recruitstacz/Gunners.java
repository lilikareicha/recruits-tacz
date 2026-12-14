package com.example.recruitstacz;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.entities.BowmanEntity;
import com.talhanation.recruits.entities.CrossBowmanEntity;
import com.talhanation.recruits.entities.MessengerEntity;
import com.talhanation.recruits.entities.SiegeEngineerEntity;
import com.talhanation.recruits.entities.VillagerNobleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import javax.annotation.Nullable;
import java.util.Set;

/** Which recruits can use guns, and the things that differ between their types. */
final class Gunners {
    private static final String SAVED_NAME = "recruitstaczName";
    private static final String GUNNER_NAME = "Rifleman";
    private static final Set<String> DEFAULT_NAMES =
            Set.of("Recruit", "Shieldman", "Bowman", "Crossbowman", "Nomad", "Horseman", "Scout");

    private Gunners() {
    }

    /** Messengers, siege engineers and nobles have other jobs and are left alone. */
    static boolean canUseGuns(Entity entity) {
        return entity instanceof AbstractRecruitEntity
                && !(entity instanceof MessengerEntity)
                && !(entity instanceof SiegeEngineerEntity)
                && !(entity instanceof VillagerNobleEntity);
    }

    /** Where the recruit has been ordered to fire, or null. Only some types can be ordered to. */
    @Nullable
    static BlockPos strategicPos(AbstractRecruitEntity recruit) {
        if (recruit instanceof CrossBowmanEntity c) return c.getShouldStrategicFire() ? c.getStrategicFirePos() : null;
        // Nomads, scouts and captains are all kinds of BowmanEntity.
        if (recruit instanceof BowmanEntity b) return b.getShouldStrategicFire() ? b.StrategicFirePos() : null;
        return null;
    }

    /**
     * Calls a recruit "Rifleman" while it carries a gun. Only default type names are replaced,
     * so names given by the player and officer titles stay.
     */
    static void updateName(AbstractRecruitEntity recruit, boolean armed) {
        Component current = recruit.getCustomName();
        if (current == null) return;
        String name = current.getString();
        String saved = recruit.getPersistentData().getString(SAVED_NAME);
        if (armed && DEFAULT_NAMES.contains(name)) {
            recruit.getPersistentData().putString(SAVED_NAME, name);
            recruit.setCustomName(Component.literal(GUNNER_NAME));
        } else if (!armed && !saved.isEmpty() && name.equals(GUNNER_NAME)) {
            recruit.setCustomName(Component.literal(saved));
            recruit.getPersistentData().remove(SAVED_NAME);
        }
    }
}
