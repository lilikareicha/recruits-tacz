package com.example.recruitstacz;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;
import java.util.UUID;

/**
 * Always running: picks up nearby ammo, restocks when next to the upkeep chest and warns the
 * owner when ammo runs low. Holds no flags, so it never blocks other goals.
 */
public class RecruitSupplyGoal extends Goal {
    private final AbstractRecruitEntity recruit;
    private int ticks;
    private int reported; // 0 fine, 1 low, 2 out

    public RecruitSupplyGoal(AbstractRecruitEntity recruit) {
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
        if (++ticks % 10 != 0) return;
        List<ItemStack> guns = Ammo.guns(recruit);
        Gunners.updateName(recruit, !guns.isEmpty());
        if (guns.isEmpty() || !Ammo.limited()) return;

        pickUpAmmo(guns);
        IItemHandler source = upkeepSource(recruit, 4.0D);
        if (source != null) Ammo.restockFrom(recruit, source);
        warnOwner(Ammo.guns(recruit));
    }

    /** The upkeep chest or animal, if it is within the given distance. */
    static IItemHandler upkeepSource(AbstractRecruitEntity recruit, double range) {
        if (!(recruit.level() instanceof ServerLevel level)) return null;
        BlockPos pos = recruit.getUpkeepPos();
        if (pos != null && pos.closerToCenterThan(recruit.position(), range) && level.isLoaded(pos)) {
            return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        }
        Entity carrier = upkeepEntity(recruit);
        if (carrier != null && carrier.isAlive() && recruit.distanceTo(carrier) <= range) {
            return carrier.getCapability(Capabilities.ItemHandler.ENTITY, null);
        }
        return null;
    }

    static Entity upkeepEntity(AbstractRecruitEntity recruit) {
        UUID id = recruit.getUpkeepUUID();
        return id != null && recruit.level() instanceof ServerLevel level ? level.getEntity(id) : null;
    }

    private void pickUpAmmo(List<ItemStack> guns) {
        for (ItemEntity drop : recruit.level().getEntitiesOfClass(ItemEntity.class,
                recruit.getBoundingBox().inflate(2.0D, 1.0D, 2.0D),
                item -> item.isAlive() && !item.hasPickUpDelay())) {
            ItemStack stack = drop.getItem();
            if (guns.stream().noneMatch(gun -> Ammo.fits(gun, stack) && Ammo.wanted(recruit, gun) > 0)) continue;
            ItemStack left = Ammo.store(recruit, stack);
            int moved = stack.getCount() - left.getCount();
            if (moved <= 0) continue;
            recruit.take(drop, moved);
            if (left.isEmpty()) drop.discard();
            else drop.setItem(left);
        }
    }

    private void warnOwner(List<ItemStack> guns) {
        if (guns.isEmpty()) return;
        int state = guns.stream().allMatch(gun -> Ammo.dry(recruit, gun)) ? 2
                : guns.stream().allMatch(gun -> Ammo.low(recruit, gun)) ? 1 : 0;
        if (state > reported) {
            Player owner = recruit.getOwner();
            if (owner == null) return; // try again when the owner is around
            owner.sendSystemMessage(Component.literal(recruit.getName().getString()
                    + (state == 2 ? ": I'm out of ammo!" : ": I'm running low on ammo.")));
        }
        reported = state;
    }
}
