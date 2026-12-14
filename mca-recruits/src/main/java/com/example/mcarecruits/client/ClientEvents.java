package com.example.mcarecruits.client;

import com.example.mcarecruits.Config;
import com.example.mcarecruits.ItemInteractions;
import com.example.mcarecruits.McaRecruits;
import com.mojang.blaze3d.platform.InputConstants;
import com.talhanation.recruits.client.gui.RecruitInventoryScreen;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.conczin.mca.client.gui.CombScreen;
import net.conczin.mca.client.gui.InteractScreen;
import net.conczin.mca.client.gui.NeedleScreen;
import net.conczin.mca.client.gui.VillagerEditorScreen;
import net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    /** Key to open MCA's interaction screen on the recruit you're looking at (default G). */
    public static final KeyMapping INTERACT_KEY = new KeyMapping("key.mcarecruits.interact",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.mcarecruits");

    private static final double KEY_REACH_SQR = 6 * 6;

    private ClientEvents() {
    }

    // ---------------------------------------------------------------- permissions as the client sees them

    private static boolean isOwner(Player player, AbstractRecruitEntity recruit) {
        return player.getUUID().equals(recruit.getOwnerUUID()) || player.hasPermissions(2);
    }

    static boolean mayEdit(Player player, AbstractRecruitEntity recruit) {
        return Config.get(Config.APPEARANCE_EDITING) && isOwner(player, recruit);
    }

    static boolean mayInteract(Player player, AbstractRecruitEntity recruit) {
        return Config.get(Config.INTERACTION) && (Config.get(Config.NON_OWNERS_CAN_INTERACT) || isOwner(player, recruit));
    }

    // ---------------------------------------------------------------- opening MCA screens

    static void openInteraction(AbstractRecruitEntity recruit) {
        Minecraft mc = Minecraft.getInstance();
        VillagerLike<?> villager = ClientLooks.interactionTarget(recruit);
        if (mc.player == null || villager == null) return;
        if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        mc.setScreen(new InteractScreen(villager));
    }

    static void openEditor(AbstractRecruitEntity recruit) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        mc.setScreen(new VillagerEditorScreen(recruit.getUUID(), mc.player.getUUID()));
    }

    @EventBusSubscriber(modid = McaRecruits.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        /** Built whenever resources reload, after all entity models are baked. */
        @SubscribeEvent
        public static void buildRenderer(EntityRenderersEvent.AddLayers event) {
            try {
                ClientLooks.renderer = new McaRecruitRenderer(event.getContext());
            } catch (Exception e) {
                ClientLooks.renderer = null;
                McaRecruits.LOGGER.error("Could not build the MCA recruit renderer; recruits keep the Recruits look", e);
            }
        }

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(INTERACT_KEY);
        }
    }

    @EventBusSubscriber(modid = McaRecruits.MOD_ID, value = Dist.CLIENT)
    public static final class GameBus {
        @SubscribeEvent
        public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientLooks.clear();
        }

        /**
         * Adds two buttons to the recruit inventory screen of MCA recruits, under the command
         * buttons: "Appearance" (left column) opens MCA's own villager editor on the recruit, whose
         * Library button opens MCA's Skin Library; "Interact" (right column) opens MCA's
         * interaction screen. Row 7 of both columns is free in Recruits' screen (row 8 on the right
         * is Promote / Special).
         */
        @SubscribeEvent
        public static void addButtons(ScreenEvent.Init.Post event) {
            if (!(event.getScreen() instanceof RecruitInventoryScreen screen)) return;
            AbstractRecruitEntity recruit = screen.getMenu().getRecruit();
            Minecraft minecraft = Minecraft.getInstance();
            if (recruit == null || minecraft.player == null || !ClientLooks.hasLook(recruit)) return;

            int leftX = screen.getGuiLeft() + 180 - 270;
            int rightX = screen.getGuiLeft() + 180;
            int y = screen.getGuiTop() + 10 + 25 * 7;

            if (mayEdit(minecraft.player, recruit)) {
                event.addListener(Button.builder(Component.translatable("mcarecruits.appearance.button"),
                        b -> openEditor(recruit)).bounds(leftX, y, 80, 20).build());
            }
            if (mayInteract(minecraft.player, recruit)) {
                event.addListener(Button.builder(Component.translatable("mcarecruits.interact.button"),
                        b -> openInteraction(recruit)).bounds(rightX, y, 80, 20).build());
            }
        }

        /** Sneak + right-click shortcuts (see ItemInteractions); the client opens the screens. */
        @SubscribeEvent
        public static void entityInteract(PlayerInteractEvent.EntityInteract event) {
            if (!event.getLevel().isClientSide() || !(event.getTarget() instanceof AbstractRecruitEntity recruit)) return;
            Player player = event.getEntity();
            ItemInteractions.Action action = ItemInteractions.actionFor(player, recruit, event.getHand(),
                    ClientLooks.hasLook(recruit), mayInteract(player, recruit), Config.get(Config.APPEARANCE_EDITING));
            if (action == ItemInteractions.Action.NONE) return;

            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);

            Minecraft mc = Minecraft.getInstance();
            switch (action) {
                case NEEDLE -> mc.setScreen(new NeedleScreen(recruit.getUUID(), player.getUUID()));
                case COMB -> mc.setScreen(new CombScreen(recruit.getUUID(), player.getUUID()));
                case INTERACT -> openInteraction(recruit);
                default -> {
                    // GIFT: handled by the server.
                }
            }
        }

        /** The interact key opens MCA's interaction screen on the MCA recruit under the crosshair. */
        @SubscribeEvent
        public static void clientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            while (INTERACT_KEY.consumeClick()) {
                if (mc.screen == null && mc.player != null
                        && mc.crosshairPickEntity instanceof AbstractRecruitEntity recruit
                        && ClientLooks.hasLook(recruit)
                        && mc.player.distanceToSqr(recruit) <= KEY_REACH_SQR
                        && mayInteract(mc.player, recruit)) {
                    openInteraction(recruit);
                }
            }
        }
    }
}
