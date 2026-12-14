package com.example.recruitstacz;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.talhanation.recruits.RecruitEvents;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import com.talhanation.recruits.entities.CrossBowmanEntity;
import com.talhanation.recruits.entities.ai.RecruitRangedCrossbowAttackGoal;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.List;

@Mod(RecruitsTacz.MOD_ID)
public class RecruitsTacz {
    public static final String MOD_ID = "recruitstacz";

    public RecruitsTacz() {
        NeoForge.EVENT_BUS.addListener(this::onJoinLevel);
        NeoForge.EVENT_BUS.addListener(this::onGunHit);
        NeoForge.EVENT_BUS.addListener(this::onSize);
    }

    private void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof CrossBowmanEntity recruit)) return;

        // The event fires again after dimension changes, so never add the goals twice.
        List<WrappedGoal> goals = List.copyOf(recruit.goalSelector.getAvailableGoals());
        if (goals.stream().anyMatch(g -> g.getGoal() instanceof RecruitGunAttackGoal)) return;

        // Stop the crossbow goal from swapping a held gun back out for a carried crossbow.
        for (WrappedGoal wrapped : goals) {
            if (wrapped.getGoal() instanceof RecruitRangedCrossbowAttackGoal crossbow) {
                recruit.goalSelector.removeGoal(crossbow);
                recruit.goalSelector.addGoal(wrapped.getPriority(), new UnlessHoldingGunGoal(recruit, crossbow));
            }
        }
        recruit.goalSelector.addGoal(0, new RecruitGunAttackGoal(recruit));
        recruit.goalSelector.addGoal(0, new RecruitProneGoal(recruit));
        recruit.goalSelector.addGoal(0, new RecruitSupplyGoal(recruit));
        recruit.goalSelector.addGoal(3, new RecruitRestockGoal(recruit));
    }

    /** A prone gunner is a much smaller target and sees from near the ground. */
    private void onSize(EntityEvent.Size event) {
        if (event.getEntity() instanceof CrossBowmanEntity && event.getPose() == Pose.SWIMMING) {
            event.setNewSize(EntityDimensions.scalable(0.6F, 0.6F)
                    .withEyeHeight(RecruitProneGoal.PRONE_EYE_HEIGHT));
        }
    }

    /** Recruit bullets follow the same ally, owner and treaty rules as their other attacks. */
    private void onGunHit(EntityHurtByGunEvent.Pre event) {
        if (event.getAttacker() instanceof AbstractRecruitEntity recruit
                && event.getHurtEntity() instanceof LivingEntity victim
                && !RecruitEvents.canAttack(recruit, victim)) {
            event.setCanceled(true);
        }
    }

    private static final class UnlessHoldingGunGoal extends Goal {
        private final CrossBowmanEntity recruit;
        private final Goal delegate;

        private UnlessHoldingGunGoal(CrossBowmanEntity recruit, Goal delegate) {
            this.recruit = recruit;
            this.delegate = delegate;
            setFlags(delegate.getFlags());
        }

        private boolean holdingGun() {
            return RecruitGunAttackGoal.isGun(recruit.getMainHandItem());
        }

        @Override public boolean canUse() { return !holdingGun() && delegate.canUse(); }
        @Override public boolean canContinueToUse() { return !holdingGun() && delegate.canContinueToUse(); }
        @Override public boolean isInterruptable() { return delegate.isInterruptable(); }
        @Override public boolean requiresUpdateEveryTick() { return delegate.requiresUpdateEveryTick(); }
        @Override public void start() { delegate.start(); }
        @Override public void stop() { delegate.stop(); }
        @Override public void tick() { delegate.tick(); }
    }
}
