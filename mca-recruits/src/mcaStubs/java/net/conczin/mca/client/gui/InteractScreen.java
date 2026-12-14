package net.conczin.mca.client.gui;

import net.conczin.mca.entity.VillagerLike;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Compile-only outline of MCA's InteractScreen. */
public class InteractScreen extends Screen {
    public InteractScreen(VillagerLike<?> villager) {
        super(Component.empty());
    }
}
