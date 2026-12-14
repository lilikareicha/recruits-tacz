package com.example.recruitstacz;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.EnumSet;

/** Walks an idle gunner who is low on ammo back to the upkeep chest. */
public class RecruitRestockGoal extends Goal {
    private static final double SEARCH_RANGE = 64.0D;

    private final AbstractRecruitEntity recruit;
    private long nextCheck;
    private int ticks;

    public RecruitRestockGoal(AbstractRecruitEntity recruit) {
        this.recruit = recruit;
        setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    private boolean free() {
        return recruit.getTarget() == null && !recruit.isFollowing() && !recruit.getShouldHoldPos()
                && !recruit.getShouldMovePos() && !recruit.getShouldMount() && !recruit.holdFormation
                && !recruit.isPassenger();
    }

    private boolean worthGoing() {
        IItemHandler source = RecruitSupplyGoal.upkeepSource(recruit, SEARCH_RANGE);
        return source != null && Ammo.hasAmmoFor(recruit, source);
    }

    @Override
    public boolean canUse() {
        if (!Ammo.limited() || !free()) return false;
        long now = recruit.level().getGameTime();
        if (now < nextCheck) return false;
        nextCheck = now + 100;
        return worthGoing();
    }

    @Override
    public boolean canContinueToUse() {
        // Give up after 30 seconds in case the chest cannot be reached.
        return free() && ticks < 600 && worthGoing();
    }

    @Override
    public void start() {
        ticks = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (ticks++ % 10 != 0) return;
        BlockPos pos = recruit.getUpkeepPos();
        Entity carrier = RecruitSupplyGoal.upkeepEntity(recruit);
        if (pos != null) recruit.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.1D);
        else if (carrier != null) recruit.getNavigation().moveTo(carrier, 1.1D);
    }

    @Override
    public void stop() {
        recruit.getNavigation().stop();
        if (ticks >= 600) nextCheck = recruit.level().getGameTime() + 1200;
    }
}
