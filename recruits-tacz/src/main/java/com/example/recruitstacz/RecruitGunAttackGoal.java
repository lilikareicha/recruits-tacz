package com.example.recruitstacz;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.util.AttachmentDataUtils;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.entities.CrossBowmanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;

public class RecruitGunAttackGoal extends Goal {
    private static final double MELEE_RANGE = 5.0D;
    private static final double MAX_RANGE = 60.0D;
    private static final int REACTION_TICKS = 10;

    private final CrossBowmanEntity recruit;
    private ItemStack drawnGun = ItemStack.EMPTY;
    private int aimTicks;
    private int burstLeft;
    private int pause;
    private int refillTicks;

    public RecruitGunAttackGoal(CrossBowmanEntity recruit) {
        this.recruit = recruit;
        // LOOK only: follow and move orders keep working, melee waits while we shoot.
        setFlags(EnumSet.of(Goal.Flag.LOOK));
    }

    public static boolean isGun(ItemStack stack) {
        return stack.getItem() instanceof IGun;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = recruit.getTarget();
        boolean hasTarget = target != null && target.isAlive() && recruit.getShouldRanged();
        if (!hasTarget && !(recruit.getShouldStrategicFire() && recruit.getStrategicFirePos() != null)) return false;
        if (recruit.getState() == 3 || recruit.needsToGetFood() || recruit.getShouldMount()) return false;

        // Too close and we carry a sword or axe: let the melee goal take over.
        if (hasTarget && recruit.distanceTo(target) < MELEE_RANGE && hasMeleeWeapon()) return false;

        if (!isGun(recruit.getMainHandItem())) recruit.switchMainHandItem(RecruitGunAttackGoal::isGun);
        return isGun(recruit.getMainHandItem());
    }

    private boolean hasMeleeWeapon() {
        return isMelee(recruit.getMainHandItem())
                || recruit.getInventory().hasAnyMatching(RecruitGunAttackGoal::isMelee);
    }

    private static boolean isMelee(ItemStack stack) {
        return stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        aimTicks = 0;
        burstLeft = 0;
        pause = 0;
        refillTicks = 0;
        recruit.setAggressive(true);
    }

    @Override
    public void stop() {
        IGunOperator.fromLivingEntity(recruit).aim(false);
        recruit.setAggressive(false);
    }

    @Override
    public void tick() {
        ItemStack stack = recruit.getMainHandItem();
        if (!(stack.getItem() instanceof IGun gun)) return;
        Optional<CommonGunIndex> index = TimelessAPI.getCommonGunIndex(gun.getGunId(stack));
        if (index.isEmpty()) return;

        IGunOperator operator = IGunOperator.fromLivingEntity(recruit);
        recruit.setSprinting(false); // TaCZ refuses to fire while sprinting

        if (stack != drawnGun) {
            drawnGun = stack;
            operator.draw(recruit::getMainHandItem);
            if (gun.getFireMode(stack) == FireMode.UNKNOWN) operator.fireSelect();
        }

        LivingEntity target = recruit.getTarget();
        BlockPos strategic = recruit.getStrategicFirePos();
        Vec3 aimAt;
        if (target != null && target.isAlive()) {
            if (!recruit.getSensing().hasLineOfSight(target) || recruit.distanceTo(target) > MAX_RANGE) {
                aimTicks = 0;
                operator.aim(false);
                return;
            }
            aimAt = target.position().add(0, target.getBbHeight() * 0.65, 0);
        } else if (recruit.getShouldStrategicFire() && strategic != null) {
            aimAt = Vec3.atCenterOf(strategic);
        } else {
            return;
        }

        recruit.getLookControl().setLookAt(aimAt.x, aimAt.y, aimAt.z, 30.0F, 30.0F);
        operator.aim(true);
        if (++aimTicks < REACTION_TICKS) return;
        if (pause > 0) {
            pause--;
            return;
        }
        if (friendInLine(aimAt)) return;

        Vec3 delta = aimAt.subtract(recruit.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance()));
        recruit.setYRot(yaw);
        recruit.setYHeadRot(yaw);
        recruit.yBodyRot = yaw;

        // Lying down steadies the aim.
        float spread = recruit.getPose() == Pose.SWIMMING ? 0.5F : 1.0F;
        float yawError = (float) recruit.getRandom().nextGaussian() * 0.8F * spread;
        float pitchError = (float) recruit.getRandom().nextGaussian() * 0.6F * spread;
        ShootResult result = operator.shoot(() -> pitch + pitchError, () -> yaw + yawError);

        switch (result) {
            case SUCCESS -> {
                refillTicks = 0;
                pause = pauseAfterShot(gun.getFireMode(stack), recruit.distanceTo(target != null ? target : recruit));
            }
            case NEED_BOLT -> operator.bolt();
            case NO_AMMO -> reload(operator, gun, stack, index.get());
            case NOT_DRAW -> operator.draw(recruit::getMainHandItem);
            default -> { } // cooling down, reloading, bolting or drawing: just wait
        }
    }

    /** Automatic guns fire short bursts, everything else fires single aimed shots. */
    private int pauseAfterShot(FireMode mode, float distance) {
        if (mode == FireMode.AUTO) {
            if (burstLeft <= 0) burstLeft = distance < 20 ? 6 : 3;
            return --burstLeft > 0 ? 0 : 15;
        }
        return 8 + recruit.getRandom().nextInt(8);
    }

    private void reload(IGunOperator operator, IGun gun, ItemStack stack, CommonGunIndex index) {
        if (RecruitsServerConfig.RangedRecruitsNeedArrowsToShoot.get()) {
            // Takes TaCZ ammo or ammo boxes from the recruit's inventory.
            operator.reload();
            return;
        }
        // Recruits' "ranged units need ammo" option is off: refill for free after 3 seconds.
        if (++refillTicks >= 60) {
            gun.setCurrentAmmoCount(stack, AttachmentDataUtils.getAmmoCountWithAttachment(stack, index.getGunData()));
            refillTicks = 0;
        }
    }

    private boolean friendInLine(Vec3 end) {
        Vec3 start = recruit.getEyePosition();
        AABB area = new AABB(start, end).inflate(1.0);
        return !recruit.level().getEntitiesOfClass(LivingEntity.class, area, other ->
                other != recruit && other != recruit.getTarget() && other.isAlive()
                        && other != recruit.getVehicle()
                        && !recruit.canAttack(other)
                        && other.getBoundingBox().inflate(0.25).clip(start, end).isPresent()
        ).isEmpty();
    }
}
