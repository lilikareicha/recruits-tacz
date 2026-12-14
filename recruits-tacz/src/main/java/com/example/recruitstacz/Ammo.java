package com.example.recruitstacz;

import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.util.AttachmentDataUtils;
import com.talhanation.recruits.config.RecruitsServerConfig;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Counting and moving the ammunition a recruit carries. */
final class Ammo {
    /** Slots below this are armor and hands. */
    static final int FIRST_BACKPACK_SLOT = 6;
    private static final int MAGAZINES_WANTED = 5;

    private Ammo() {
    }

    /** False when Recruits is set to give ranged units unlimited ammunition. */
    static boolean limited() {
        return RecruitsServerConfig.RangedRecruitsNeedArrowsToShoot.get();
    }

    static List<ItemStack> guns(AbstractRecruitEntity recruit) {
        List<ItemStack> guns = new ArrayList<>();
        if (RecruitGunAttackGoal.isGun(recruit.getMainHandItem())) guns.add(recruit.getMainHandItem());
        SimpleContainer inventory = recruit.getInventory();
        for (int i = FIRST_BACKPACK_SLOT; i < inventory.getContainerSize(); i++) {
            if (RecruitGunAttackGoal.isGun(inventory.getItem(i))) guns.add(inventory.getItem(i));
        }
        return guns;
    }

    static boolean fits(ItemStack gun, ItemStack stack) {
        if (stack.getItem() instanceof IAmmo ammo) return ammo.isAmmoOfGun(gun, stack);
        return stack.getItem() instanceof IAmmoBox box && box.isAmmoBoxOfGun(gun, stack) && rounds(stack) > 0;
    }

    private static int rounds(ItemStack stack) {
        if (stack.getItem() instanceof IAmmoBox box) {
            return box.isCreative(stack) || box.isAllTypeCreative(stack) ? 9999 : box.getAmmoCount(stack);
        }
        return stack.getCount();
    }

    /** Rounds available for this gun outside its magazine. */
    static int reserve(AbstractRecruitEntity recruit, ItemStack gunStack) {
        if (!(gunStack.getItem() instanceof IGun gun)) return 0;
        if (gun.useDummyAmmo(gunStack)) return gun.getDummyAmmoAmount(gunStack);
        SimpleContainer inventory = recruit.getInventory();
        int total = 0;
        for (int i = FIRST_BACKPACK_SLOT; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (fits(gunStack, stack)) total += rounds(stack);
        }
        return total;
    }

    private static int magazine(ItemStack gunStack) {
        Optional<CommonGunIndex> index = RecruitGunAttackGoal.indexOf(gunStack);
        return index.map(i -> Math.max(1, AttachmentDataUtils.getAmmoCountWithAttachment(gunStack, i.getGunData())))
                .orElse(1);
    }

    /** True if the gun cannot fire or be reloaded. */
    static boolean dry(AbstractRecruitEntity recruit, ItemStack gunStack) {
        if (!limited() || !(gunStack.getItem() instanceof IGun gun)) return false;
        Optional<CommonGunIndex> index = RecruitGunAttackGoal.indexOf(gunStack);
        if (index.isEmpty() || index.get().getGunData().getReloadData().isInfinite()) return false;
        return gun.getCurrentAmmoCount(gunStack) <= 0 && !gun.hasBulletInBarrel(gunStack)
                && reserve(recruit, gunStack) <= 0;
    }

    /** Fewer than two spare magazines. */
    static boolean low(AbstractRecruitEntity recruit, ItemStack gunStack) {
        return limited() && reserve(recruit, gunStack) < magazine(gunStack) * 2;
    }

    static int wanted(AbstractRecruitEntity recruit, ItemStack gunStack) {
        return Math.max(0, magazine(gunStack) * MAGAZINES_WANTED - reserve(recruit, gunStack));
    }

    /** Puts as much of the stack as fits into the backpack and returns what is left over. */
    static ItemStack store(AbstractRecruitEntity recruit, ItemStack stack) {
        SimpleContainer inventory = recruit.getInventory();
        ItemStack left = stack.copy();
        for (int i = FIRST_BACKPACK_SLOT; i < inventory.getContainerSize() && !left.isEmpty(); i++) {
            ItemStack slot = inventory.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, left)) {
                int moved = Math.min(left.getCount(), slot.getMaxStackSize() - slot.getCount());
                slot.grow(moved);
                left.shrink(moved);
            }
        }
        for (int i = FIRST_BACKPACK_SLOT; i < inventory.getContainerSize() && !left.isEmpty(); i++) {
            if (inventory.getItem(i).isEmpty()) inventory.setItem(i, left.split(left.getMaxStackSize()));
        }
        inventory.setChanged();
        return left;
    }

    private static boolean hasRoomFor(AbstractRecruitEntity recruit, ItemStack stack) {
        SimpleContainer inventory = recruit.getInventory();
        for (int i = FIRST_BACKPACK_SLOT; i < inventory.getContainerSize(); i++) {
            ItemStack slot = inventory.getItem(i);
            if (slot.isEmpty() || (ItemStack.isSameItemSameComponents(slot, stack)
                    && slot.getCount() < slot.getMaxStackSize())) return true;
        }
        return false;
    }

    /** Takes ammunition for every carried gun from a container. */
    static void restockFrom(AbstractRecruitEntity recruit, IItemHandler source) {
        for (ItemStack gun : guns(recruit)) {
            for (int i = 0; i < source.getSlots(); i++) {
                int wanted = wanted(recruit, gun);
                if (wanted <= 0) break;
                ItemStack offered = source.getStackInSlot(i);
                if (!fits(gun, offered) || !hasRoomFor(recruit, offered)) continue;
                int amount = offered.getItem() instanceof IAmmo ? Math.min(wanted, offered.getCount()) : 1;
                ItemStack taken = source.extractItem(i, amount, false);
                ItemStack left = store(recruit, taken);
                if (!left.isEmpty()) source.insertItem(i, left, false);
            }
        }
    }

    static boolean hasAmmoFor(AbstractRecruitEntity recruit, IItemHandler source) {
        for (ItemStack gun : guns(recruit)) {
            if (!low(recruit, gun)) continue;
            for (int i = 0; i < source.getSlots(); i++) {
                ItemStack offered = source.getStackInSlot(i);
                if (fits(gun, offered) && hasRoomFor(recruit, offered)) return true;
            }
        }
        return false;
    }
}
