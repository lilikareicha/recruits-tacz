package com.example.recruitstacz;

import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.talhanation.recruits.entities.CrossBowmanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Decides when a gunner on Hold Position lies down. Holds no flags, so it never blocks other goals. */
public class RecruitProneGoal extends Goal {
    public static final float PRONE_EYE_HEIGHT = 0.4F;
    private static final double GO_PRONE_DISTANCE = 12.0D;
    private static final double STAND_UP_DISTANCE = 10.0D;
    private static final int STAY_DOWN_TICKS = 100;
    private static final int GET_DOWN_AGAIN_TICKS = 40;

    private final CrossBowmanEntity recruit;
    private int stayDown;
    private int cooldown;

    public RecruitProneGoal(CrossBowmanEntity recruit) {
        this.recruit = recruit;
    }

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (cooldown > 0) cooldown--;
        if (stayDown > 0) stayDown--;

        boolean prone = recruit.getPose() == Pose.SWIMMING;
        if (!mayLieDown()) {
            stayDown = 0;
            standUp(prone);
            return;
        }

        LivingEntity target = recruit.getTarget();
        BlockPos strategic = recruit.getStrategicFirePos();
        if (target != null && target.isAlive()) {
            double distance = recruit.distanceTo(target);
            // Stand if the enemy is close, or if lying down would hide it behind cover.
            if (distance < STAND_UP_DISTANCE || !clearFromGround(target.getEyePosition())) {
                stayDown = 0;
                standUp(prone);
                return;
            }
            if (recruit.getShouldRanged() && (prone || distance > GO_PRONE_DISTANCE)) stayDown = STAY_DOWN_TICKS;
        } else if (recruit.getShouldStrategicFire() && strategic != null
                && clearFromGround(Vec3.atCenterOf(strategic.above()))) {
            stayDown = STAY_DOWN_TICKS;
        }

        if (stayDown > 0) {
            if (prone || cooldown == 0) IGunOperator.fromLivingEntity(recruit).crawl(true);
        } else {
            standUp(prone);
        }
    }

    private boolean mayLieDown() {
        ItemStack stack = recruit.getMainHandItem();
        if (!(stack.getItem() instanceof IGun gun) || !gun.isCanCrawl(stack)) return false;
        GunStyle style = RecruitGunAttackGoal.indexOf(stack).map(GunStyle::of).orElse(null);
        if (style == null || !style.prone) return false;
        boolean ordered = recruit.getShouldHoldPos()
                || (style.proneWithoutOrder && !recruit.isFollowing() && !recruit.holdFormation);
        return ordered && !recruit.getShouldMovePos() && !recruit.getShouldMount()
                && !recruit.isPassenger() && !recruit.isInWater() && recruit.onGround()
                && recruit.getNavigation().isDone();
    }

    private boolean clearFromGround(Vec3 to) {
        Vec3 from = new Vec3(recruit.getX(), recruit.getY() + PRONE_EYE_HEIGHT, recruit.getZ());
        return recruit.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, recruit)).getType() == HitResult.Type.MISS;
    }

    private void standUp(boolean prone) {
        if (!prone) return;
        IGunOperator.fromLivingEntity(recruit).crawl(false);
        cooldown = GET_DOWN_AGAIN_TICKS;
    }
}
