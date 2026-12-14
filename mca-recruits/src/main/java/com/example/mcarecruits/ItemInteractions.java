package com.example.mcarecruits;

import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.item.CombItem;
import net.conczin.mca.item.NeedleAndThreadItem;
import net.conczin.mca.item.SpecialCaseGift;
import net.conczin.mca.network.c2s.InteractionVillagerMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Sneak + right-click on an MCA recruit:
 * - with a wedding ring, engagement ring, bouquet or matchmaker's ring: gives it, like gift mode in
 *   MCA's interaction screen (proposals, engagement, marriage);
 * - with a needle and thread or a comb (owner): opens MCA's clothing or hair screen;
 * - with an empty hand (anyone but the owner, whose sneak-click opens the Recruits inventory):
 *   opens MCA's interaction screen.
 * The screens open on the client (see ClientEvents); here the server just stops Recruits' own
 * right-click from running too.
 */
public final class ItemInteractions {
    private ItemInteractions() {
    }

    public enum Action {
        NONE, GIFT, NEEDLE, COMB, INTERACT
    }

    /** What sneak + right-click does, worked out the same way on client and server. */
    public static Action actionFor(Player player, AbstractRecruitEntity recruit, InteractionHand hand,
                                   boolean hasLook, boolean interactionAllowed, boolean editingAllowed) {
        if (!player.isShiftKeyDown() || hand != InteractionHand.MAIN_HAND || !hasLook) return Action.NONE;
        ItemStack stack = player.getMainHandItem();
        boolean owner = player.getUUID().equals(recruit.getOwnerUUID()) || player.hasPermissions(2);

        if (stack.getItem() instanceof SpecialCaseGift) return interactionAllowed ? Action.GIFT : Action.NONE;
        if (stack.getItem() instanceof NeedleAndThreadItem) return owner && editingAllowed ? Action.NEEDLE : Action.NONE;
        if (stack.getItem() instanceof CombItem) return owner && editingAllowed ? Action.COMB : Action.NONE;
        if (stack.isEmpty() && !player.getUUID().equals(recruit.getOwnerUUID())) {
            return interactionAllowed ? Action.INTERACT : Action.NONE;
        }
        return Action.NONE;
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()
                || !(event.getTarget() instanceof AbstractRecruitEntity recruit)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Action action = actionFor(player, recruit, event.getHand(), McaLook.get(recruit) != null,
                McaInteractions.mayInteract(player, recruit), McaEditing.canEdit(player, recruit));
        if (action == Action.NONE) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (action == Action.GIFT) {
            // Same path as the gift button of MCA's interaction screen (handled on the recruit's
            // hidden MCA villager, then saved back).
            new InteractionVillagerMessage("gift", recruit.getUUID()).handleServer(player);
        }
    }
}
