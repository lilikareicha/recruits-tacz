package com.example.mcarecruits;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.entity.VillagerLike;
import net.conczin.mca.entity.ai.relationship.EntityRelationship;
import net.conczin.mca.entity.ai.relationship.RelationshipState;
import net.conczin.mca.entity.ai.relationship.RelationshipType;
import net.conczin.mca.server.world.data.FamilyTree;
import net.conczin.mca.server.world.data.FamilyTreeNode;
import net.conczin.mca.server.world.data.Village;
import net.conczin.mca.server.world.data.VillageManager;
import net.conczin.mca.server.world.data.VillagerTrackerManager;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Keeps MCA family links by letting the recruit take over the villager's UUID. MCA's family tree,
 * marriages (with players and villagers), children and village residents all point at that UUID,
 * so they now point at the recruit.
 */
public final class FamilyLinks {
    /** Recruit waiting to be added to the world, and the MCA villager it replaces. */
    private static final Map<AbstractRecruitEntity, Villager> PENDING = Collections.synchronizedMap(new WeakHashMap<>());

    private static final int MOURNING_TICKS = 20 * 60;

    private FamilyLinks() {
    }

    // ---------------------------------------------------------------- hiring

    /**
     * Called from applyVariantFromVillager, before Recruits hires the recruit or adds it to a group,
     * so everything Recruits stores about the recruit uses the villager's UUID from the start.
     */
    public static void takeOverIdentity(AbstractRecruitEntity recruit, Villager villager) {
        if (!(villager instanceof VillagerLike<?>) || !(villager.level() instanceof ServerLevel level)) return;
        if (!Config.get(Config.FAMILY_LINKS)) return;
        recruit.setUUID(villager.getUUID());
        PENDING.put(recruit, villager);
        RecruitRegistry.get(level).add(villager.getUUID());
    }

    /**
     * Called just before Recruits adds the recruit to the world. Two entities can't share a UUID in
     * a world, so the villager is removed now instead of right after (Recruits removes it anyway).
     */
    public static void beforeAdd(AbstractRecruitEntity recruit) {
        Villager villager = PENDING.remove(recruit);
        if (villager != null && !villager.isRemoved() && villager.getUUID().equals(recruit.getUUID())) {
            villager.discard();
        }
    }

    // ---------------------------------------------------------------- family tree helpers

    static Optional<FamilyTreeNode> node(ServerLevel level, UUID id) {
        return FamilyTree.get(level).getOrEmpty(id);
    }

    /** Spouse, parents, children and siblings. */
    static Set<UUID> relatives(FamilyTreeNode node) {
        Set<UUID> ids = new HashSet<>();
        ids.add(node.partner());
        ids.add(node.father());
        ids.add(node.mother());
        ids.addAll(node.children());
        ids.addAll(node.siblings());
        ids.remove(Util.NIL_UUID);
        ids.remove(null);
        return ids;
    }

    static boolean isMcaRecruit(Entity entity) {
        return entity instanceof AbstractRecruitEntity recruit && McaLook.get(recruit) != null;
    }

    // ---------------------------------------------------------------- deaths

    /**
     * When a recruit or an MCA villager with a family dies:
     * - a dying recruit's family tree entry is marked deceased and MCA's own death logic runs (relatives
     *   and spouse are told, the marriage ends);
     * - a recruit spouse becomes a widow or widower;
     * - MCA recruits in the family mourn;
     * - a dying recruit leaves its MCA village and its last position is kept for the villager tracker.
     */
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity().level() instanceof ServerLevel level)) return;
        LivingEntity dead = event.getEntity();
        boolean deadRecruit = isMcaRecruit(dead);
        if (!deadRecruit && !(dead instanceof VillagerLike<?>)) return;

        try {
            Optional<FamilyTreeNode> found = node(level, dead.getUUID());
            if (deadRecruit) {
                RecruitRegistry.get(level).remove(dead.getUUID());
                leaveVillages(level, dead.getUUID());
            }
            if (found.isEmpty()) return; // not a hired MCA villager: no family
            FamilyTreeNode node = found.get();
            if (deadRecruit && Config.get(Config.TRACK_RECRUITS)) VillagerTrackerManager.update(dead);

            UUID partner = node.partner();
            Set<UUID> relatives = relatives(node);

            if (deadRecruit) {
                node.setDeceased(true);
                new RecruitRelationship(level, dead.getUUID(), node)
                        .onTragedy(event.getSource(), null, RelationshipType.SELF, dead);
                widowRecruit(level, partner, dead.getUUID());
            } else {
                // An MCA villager: MCA ends the marriage after this event; widow a recruit spouse after that.
                MinecraftServer server = level.getServer();
                server.tell(new TickTask(server.getTickCount(), () -> widowRecruit(level, partner, dead.getUUID())));
            }

            if (Config.get(Config.MOURNING)) {
                mourn(level, relatives, dead);
            }
        } catch (Exception e) {
            McaRecruits.LOGGER.error("Could not update the MCA family of {}", dead.getUUID(), e);
        }
    }

    /** MCA only widows a spouse it can see as a villager or player; this does it for recruits. */
    private static void widowRecruit(ServerLevel level, UUID partner, UUID deceased) {
        if (partner == null || Util.NIL_UUID.equals(partner) || !RecruitRegistry.get(level).contains(partner)) return;
        node(level, partner).ifPresent(spouse -> {
            UUID current = spouse.partner();
            if (Util.NIL_UUID.equals(current) || deceased.equals(current)) {
                spouse.setRelationshipState(RelationshipState.WIDOW);
                spouse.setName(spouse.getName()); // saves the family tree
            }
        });
    }

    private static void mourn(ServerLevel level, Set<UUID> relatives, LivingEntity dead) {
        for (UUID id : relatives) {
            Entity relative = level.getEntity(id);
            if (relative instanceof AbstractRecruitEntity recruit && recruit.isAlive() && isMcaRecruit(recruit)) {
                recruit.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MOURNING_TICKS, 0, false, true, true));
                if (recruit.getOwner() instanceof ServerPlayer owner) {
                    owner.displayClientMessage(Component.translatable("mcarecruits.family.mourning_owner",
                            recruit.getDisplayName(), dead.getDisplayName()), false);
                }
            }
        }
    }

    static void leaveVillages(ServerLevel level, UUID id) {
        for (Village village : VillageManager.get(level)) {
            if (village.getResidentNames().containsKey(id)) {
                village.removeResident(id);
            }
        }
    }

    /**
     * Lets MCA's own death logic run for a recruit: tells parents, siblings and spouse (players
     * included) and ends the marriage.
     */
    private record RecruitRelationship(ServerLevel world, UUID id, FamilyTreeNode node) implements EntityRelationship {
        @Override
        public ServerLevel getWorld() {
            return world;
        }

        @Override
        public UUID getUUID() {
            return id;
        }

        @Override
        public FamilyTreeNode getFamilyEntry() {
            return node;
        }
    }
}
