package com.example.recruitstacz;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.gun.ExplosionData;
import com.tacz.guns.util.AttachmentDataUtils;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.entities.CrossBowmanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

public class RecruitGunAttackGoal extends Goal {
    private static final double MELEE_RANGE = 5.0D;
    /** Extra aiming error at level 1, in degrees. It shrinks to nothing at the maximum level. */
    private static final float ROOKIE_ERROR = 4.0F;

    private final CrossBowmanEntity recruit;
    private ItemStack drawnGun = ItemStack.EMPTY;
    private int aimTicks;
    private int burstLeft;
    private int pause;
    private int refillTicks;
    private boolean advancing;
    private long nextSpot;
    private LivingEntity lastTarget;
    private boolean rushed;
    private long nextReloadCall;

    public RecruitGunAttackGoal(CrossBowmanEntity recruit) {
        this.recruit = recruit;
        // LOOK only: follow and move orders keep working, melee waits while we shoot.
        setFlags(EnumSet.of(Goal.Flag.LOOK));
    }

    public static boolean isGun(ItemStack stack) {
        return stack.getItem() instanceof IGun;
    }

    /** The index of the gun in the main hand, or empty if it isn't holding a usable gun. */
    static Optional<CommonGunIndex> indexOf(ItemStack stack) {
        return stack.getItem() instanceof IGun gun
                ? TimelessAPI.getCommonGunIndex(gun.getGunId(stack)) : Optional.empty();
    }

    @Override
    public boolean canUse() {
        spotDistantEnemies();
        LivingEntity target = recruit.getTarget();
        boolean hasTarget = target != null && target.isAlive() && recruit.getShouldRanged();
        if (!hasTarget && !(recruit.getShouldStrategicFire() && recruit.getStrategicFirePos() != null)) return false;
        if (recruit.getState() == 3 || recruit.needsToGetFood() || recruit.getShouldMount()) return false;

        // Too close and we carry a sword or axe: let the melee goal take over.
        if (hasTarget && recruit.distanceTo(target) < MELEE_RANGE && hasMeleeWeapon()) return false;

        if (!isGun(recruit.getMainHandItem())) recruit.switchMainHandItem(RecruitGunAttackGoal::isGun);
        chooseWeapon(hasTarget ? recruit.distanceTo(target) : Double.MAX_VALUE);
        return isGun(recruit.getMainHandItem());
    }

    private static boolean isPistol(ItemStack stack) {
        return indexOf(stack).map(GunStyle::of).orElse(null) == GunStyle.PISTOL;
    }

    /**
     * Uses the main gun unless it is empty, or it is a launcher and the enemy is too close for it.
     * Then a carried pistol takes over.
     */
    private void chooseWeapon(double distance) {
        ItemStack primary = Ammo.guns(recruit).stream().filter(stack -> !isPistol(stack)).findFirst().orElse(null);
        if (primary == null) return;
        boolean launcher = indexOf(primary).map(GunStyle::of).orElse(null) == GunStyle.LAUNCHER;
        // Different distances for switching there and back, so it does not flicker.
        rushed = launcher && distance < (rushed ? 18.0D : 14.0D);

        boolean sidearm = (rushed || Ammo.dry(recruit, primary))
                && Ammo.guns(recruit).stream().anyMatch(stack -> isPistol(stack) && !Ammo.dry(recruit, stack));
        if (sidearm) {
            recruit.switchMainHandItem(stack -> isPistol(stack) && !Ammo.dry(recruit, stack));
        } else {
            recruit.switchMainHandItem(stack -> isGun(stack) && !isPistol(stack));
        }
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
        lastTarget = null;
        burstLeft = 0;
        pause = 0;
        refillTicks = 0;
        recruit.setAggressive(true);
    }

    @Override
    public void stop() {
        stopAdvancing();
        IGunOperator.fromLivingEntity(recruit).aim(false);
        recruit.setAggressive(false);
    }

    @Override
    public void tick() {
        LivingEntity enemy = recruit.getTarget();
        if (recruit.tickCount % 10 == 0) {
            chooseWeapon(enemy != null ? recruit.distanceTo(enemy) : Double.MAX_VALUE);
        }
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

        GunStyle style = GunStyle.of(index.get());
        LivingEntity target = recruit.getTarget();
        BlockPos strategic = recruit.getStrategicFirePos();
        if (target != lastTarget) {
            lastTarget = target;
            aimTicks = 0;
            burstLeft = 0;
        }
        double distance;
        Vec3 aimAt;
        if (target != null && target.isAlive()) {
            distance = recruit.distanceTo(target);
            boolean canSee = recruit.getSensing().hasLineOfSight(target);
            advance(style, target, distance, canSee);
            if (!canSee || distance > style.maxRange) {
                aimTicks = 0;
                operator.aim(false);
                return;
            }
            aimAt = target.position().add(0, target.getBbHeight() * 0.65, 0);
        } else if (recruit.getShouldStrategicFire() && strategic != null) {
            aimAt = Vec3.atCenterOf(strategic);
            distance = recruit.getEyePosition().distanceTo(aimAt);
            stopAdvancing();
        } else {
            return;
        }

        recruit.getLookControl().setLookAt(aimAt.x, aimAt.y, aimAt.z, 30.0F, 30.0F);
        operator.aim(true);
        chooseFireMode(gun, stack, index.get(), distance < style.autoRange);
        if (++aimTicks < style.reactionTicks) return;
        if (pause > 0) {
            pause--;
            return;
        }
        if (friendInLine(aimAt)) return;
        if (style == GunStyle.LAUNCHER && blastUnsafe(index.get(), aimAt)) return;

        Vec3 delta = aimAt.add(0, bulletDrop(index.get(), distance), 0).subtract(recruit.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance()));
        recruit.setYRot(yaw);
        recruit.setYHeadRot(yaw);
        recruit.yBodyRot = yaw;

        // Lying down steadies the aim.
        float steady = recruit.getPose() == Pose.SWIMMING ? 0.5F : 1.0F;
        float error = (0.8F * style.spread + inexperience(style)) * steady;
        float yawError = (float) recruit.getRandom().nextGaussian() * error;
        float pitchError = (float) recruit.getRandom().nextGaussian() * error * 0.75F;
        ShootResult result = operator.shoot(() -> pitch + pitchError, () -> yaw + yawError);

        switch (result) {
            case SUCCESS -> {
                refillTicks = 0;
                pause = pauseAfterShot(style, gun.getFireMode(stack), distance);
            }
            case NEED_BOLT -> operator.bolt();
            case NO_AMMO -> reload(operator, gun, stack, index.get());
            case NOT_DRAW -> operator.draw(recruit::getMainHandItem);
            default -> { } // cooling down, reloading, bolting or drawing: just wait
        }
    }

    private float inexperience(GunStyle style) {
        int maxLevel = RecruitsServerConfig.RecruitsMaxXpLevel.get();
        float skill = Mth.clamp((recruit.getXpLevel() - 1) / (float) Math.max(1, maxLevel - 1), 0.0F, 1.0F);
        // Halved for launchers, so that a rookie's wild rocket is less likely to land among friends.
        float rookie = style == GunStyle.LAUNCHER ? ROOKIE_ERROR * 0.5F : ROOKIE_ERROR;
        return rookie * (1.0F - skill);
    }

    /** Automatic fire comes in bursts sized by the style, everything else is one shot then a pause. */
    private int pauseAfterShot(GunStyle style, FireMode mode, double distance) {
        int pauseLength = style.pauseTicks + recruit.getRandom().nextInt(style.pauseRandom);
        if (mode != FireMode.AUTO) return pauseLength;
        if (burstLeft <= 0) burstLeft = distance < 20 ? style.burstNear : style.burstFar;
        return --burstLeft > 0 ? 0 : pauseLength;
    }

    private void chooseFireMode(IGun gun, ItemStack stack, CommonGunIndex index, boolean automatic) {
        List<FireMode> preferred = automatic
                ? List.of(FireMode.AUTO, FireMode.BURST, FireMode.SEMI)
                : List.of(FireMode.SEMI, FireMode.BURST, FireMode.AUTO);
        for (FireMode mode : preferred) {
            if (!index.getGunData().getFireModeSet().contains(mode)) continue;
            if (gun.getFireMode(stack) != mode) {
                gun.setFireMode(stack, mode);
                AttachmentPropertyManager.postChangeEvent(recruit, stack);
                burstLeft = 0;
            }
            return;
        }
    }

    /** Short range guns walk in, but never against a follow, hold, move or formation order. */
    private void advance(GunStyle style, LivingEntity target, double distance, boolean canSee) {
        boolean free = !recruit.getShouldHoldPos() && !recruit.getShouldMovePos() && !recruit.isFollowing()
                && !recruit.holdFormation && !recruit.isPassenger();
        if (free && canSee && style.advanceBeyond > 0 && distance > style.advanceBeyond) {
            if (!advancing || recruit.tickCount % 10 == 0) recruit.getNavigation().moveTo(target, 1.1D);
            advancing = true;
        } else {
            stopAdvancing();
        }
    }

    private void stopAdvancing() {
        if (advancing) recruit.getNavigation().stop();
        advancing = false;
    }

    /** Recruits only notice enemies about 40 blocks out, so long range gunners look farther. */
    private void spotDistantEnemies() {
        if (recruit.getTarget() != null || !recruit.getShouldRanged() || recruit.getState() == 3) return;
        long now = recruit.level().getGameTime();
        if (now < nextSpot) return;
        nextSpot = now + 40;

        Optional<CommonGunIndex> index = indexOf(recruit.getMainHandItem());
        if (index.isEmpty()) return;
        GunStyle style = GunStyle.of(index.get());
        if (style != GunStyle.SNIPER && style != GunStyle.DMR && style != GunStyle.MG) return;

        double range = style.maxRange;
        recruit.level().getEntitiesOfClass(LivingEntity.class, recruit.getBoundingBox().inflate(range, 24, range),
                        other -> other != recruit && other.isAlive() && recruit.distanceTo(other) <= range
                                && recruit.shouldAttack(other) && recruit.getSensing().hasLineOfSight(other))
                .stream()
                .min(Comparator.comparingDouble(recruit::distanceToSqr))
                .ifPresent(recruit::setTarget);
    }

    /** True if the explosion would catch the shooter or someone it must not hurt. */
    private boolean blastUnsafe(CommonGunIndex index, Vec3 impact) {
        ExplosionData explosion = index.getBulletData().getExplosionData();
        double radius = explosion == null ? 4.0D : explosion.getRadius();
        if (recruit.position().distanceTo(impact) < Math.max(12.0D, radius * 2 + 2)) return true;
        return !recruit.level().getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(radius + 1),
                other -> other != recruit && other != recruit.getTarget() && other.isAlive()
                        && !recruit.canAttack(other)
                        && other.position().distanceTo(impact) <= radius + 1
        ).isEmpty();
    }

    /** How far to aim above the target so that slow projectiles still arrive. */
    private static double bulletDrop(CommonGunIndex index, double distance) {
        double blocksPerTick = index.getBulletData().getSpeed() / 20.0D;
        if (blocksPerTick <= 0) return 0;
        double ticks = distance / blocksPerTick;
        return Math.min(6.0D, 0.5D * Math.max(0, index.getBulletData().getGravity()) * ticks * ticks);
    }

    private void reload(IGunOperator operator, IGun gun, ItemStack stack, CommonGunIndex index) {
        if (RecruitsServerConfig.RangedRecruitsNeedArrowsToShoot.get()) {
            // Takes TaCZ ammo or ammo boxes from the recruit's inventory.
            boolean wasReloading = operator.getDataHolder().reloadStateType.isReloading();
            operator.reload();
            if (!wasReloading && operator.getDataHolder().reloadStateType.isReloading()) callReload();
            return;
        }
        // Recruits' "ranged units need ammo" option is off: refill for free after 3 seconds.
        if (refillTicks == 0) callReload();
        if (++refillTicks >= 60) {
            gun.setCurrentAmmoCount(stack, AttachmentDataUtils.getAmmoCountWithAttachment(stack, index.getGunData()));
            refillTicks = 0;
        }
    }

    /** Shows above the owner's hotbar, so a whole squad reloading does not flood the chat. */
    private void callReload() {
        Player owner = recruit.getOwner();
        long now = recruit.level().getGameTime();
        if (owner == null || now < nextReloadCall || recruit.distanceTo(owner) > 32) return;
        nextReloadCall = now + 200;
        owner.displayClientMessage(Component.literal(recruit.getName().getString() + ": Reloading!"), true);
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
