package com.skallistey.equivalentintegrations.emc;

import java.math.BigInteger;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.proxy.ITransmutationProxy;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Keeps the offline EMC shadow aligned with ProjectE when players leave or join.
 */
@Mod.EventBusSubscriber(modid = "equivalentintegrations")
public final class EmcLifecycleEvents {
    private EmcLifecycleEvents() {
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null || server.isStopped()) {
            return;
        }

        BigInteger currentBalance = transmutationProxy()
                .getKnowledgeProviderFor(player.getUUID())
                .getEmc()
                .max(BigInteger.ZERO);

        // Capture the last authoritative online value before ProjectE saves the player.
        OfflineEmcSavedData.get(server).put(player.getUUID(), currentBalance);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        OfflineEmcSavedData offlineData = OfflineEmcSavedData.get(server);
        if (!offlineData.contains(player.getUUID())) {
            return;
        }

        BigInteger offlineBalance = offlineData.get(player.getUUID());
        IKnowledgeProvider provider = transmutationProxy().getKnowledgeProviderFor(player.getUUID());
        provider.setEmc(offlineBalance);
        provider.syncEmc(player);

        // Remove only after ProjectE accepted the online balance and sync was issued.
        offlineData.remove(player.getUUID());
    }

    private static ITransmutationProxy transmutationProxy() {
        ITransmutationProxy proxy = ProjectEAPI.getTransmutationProxy();
        if (proxy == null) {
            throw new IllegalStateException("ProjectE transmutation API is unavailable");
        }
        return proxy;
    }
}
