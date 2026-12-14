package com.example.mcarecruits;

import com.example.mcarecruits.client.ClientLooks;
import com.talhanation.recruits.entities.AbstractRecruitEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(McaRecruits.MOD_ID)
public class McaRecruits {
    public static final String MOD_ID = "mcarecruits";
    public static final Logger LOGGER = LoggerFactory.getLogger("MCA Recruits");

    public McaRecruits(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Config.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);

        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onStartTracking);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingDeathEvent.class, FamilyLinks::onDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, EntityJoinLevelEvent.class, RecruitUpkeep::onJoin);
        NeoForge.EVENT_BUS.addListener(EntityTickEvent.Post.class, RecruitUpkeep::onTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, PlayerInteractEvent.EntityInteract.class, ItemInteractions::onEntityInteract);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToClient(LookPayload.TYPE, LookPayload.CODEC,
                (payload, context) -> ClientLooks.receive(payload));
    }

    /** Sends a recruit's MCA look to each player who starts seeing it. */
    private void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof AbstractRecruitEntity recruit
                && event.getEntity() instanceof ServerPlayer player) {
            CompoundTag look = McaLook.get(recruit);
            if (look != null) {
                PacketDistributor.sendToPlayer(player, new LookPayload(recruit.getUUID(), look));
            }
        }
    }
}
