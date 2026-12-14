package com.example.mcarecruits;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.server.world.data.FamilyTreeNode;
import net.conczin.mca.server.world.data.Village;
import net.conczin.mca.server.world.data.VillageManager;
import net.conczin.mca.server.world.data.VillagerTrackerManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Things done regularly for MCA recruits, and the random MCA look for other recruits. */
public final class RecruitUpkeep {
    private static final int INTERVAL = 100; // 5 seconds
    private static final double MORALE_RANGE_SQR = 16 * 16;
    private static final int MORALE_TICKS = INTERVAL + 40;

    private RecruitUpkeep() {
    }

    /** Recruits that weren't MCA villagers get a random MCA look when they first enter a world. */
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)
                || !(event.getEntity() instanceof AbstractRecruitEntity recruit)
                || McaLook.get(recruit) != null
                || !Config.get(Config.LOOKS_FOR_OTHER_RECRUITS)) {
            return;
        }
        try {
            CompoundTag look = McaLook.randomLook(recruit);
            if (look != null) McaLook.set(recruit, look);
        } catch (Exception e) {
            McaRecruits.LOGGER.error("Could not give recruit {} an MCA look", recruit.getUUID(), e);
        }
    }

    public static void onTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof AbstractRecruitEntity recruit)
                || !(recruit.level() instanceof ServerLevel level)
                || (recruit.tickCount + recruit.getId()) % INTERVAL != 0
                || !recruit.isAlive()
                || McaLook.get(recruit) == null) {
            return;
        }
        try {
            Optional<FamilyTreeNode> node = FamilyLinks.node(level, recruit.getUUID());
            if (node.isEmpty()) return; // not a hired MCA villager: no family, village or tracker entry

            RecruitRegistry.get(level).add(recruit.getUUID());
            syncName(level, recruit, node.get());
            if (Config.get(Config.TRACK_RECRUITS)) VillagerTrackerManager.update(recruit);
            if (Config.get(Config.FAMILY_MORALE)) familyMorale(level, recruit, node.get());
        } catch (Exception e) {
            McaRecruits.LOGGER.error("MCA upkeep failed for recruit {}", recruit.getUUID(), e);
        }
    }

    /** A rename through Recruits (or a name tag) also renames the recruit in MCA's family tree and village. */
    private static void syncName(ServerLevel level, AbstractRecruitEntity recruit, FamilyTreeNode node) {
        Component customName = recruit.getCustomName();
        if (customName == null) return;
        String name = customName.getString();
        if (name.isBlank() || name.equals(node.getName())) return;

        node.setName(name);
        for (Village village : VillageManager.get(level)) {
            Map<UUID, String> residents = village.getResidentNames();
            if (residents.containsKey(recruit.getUUID())) {
                residents.put(recruit.getUUID(), name);
                village.markDirty();
            }
        }
    }

    /** Resistance I while a living relative (recruit, villager or player) is close by. */
    private static void familyMorale(ServerLevel level, AbstractRecruitEntity recruit, FamilyTreeNode node) {
        for (UUID id : FamilyLinks.relatives(node)) {
            Entity relative = level.getEntity(id);
            if (relative == null) relative = level.getPlayerByUUID(id);
            if (relative != null && relative.isAlive() && relative.distanceToSqr(recruit) <= MORALE_RANGE_SQR) {
                recruit.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, MORALE_TICKS, 0, true, false, true));
                return;
            }
        }
    }
}
