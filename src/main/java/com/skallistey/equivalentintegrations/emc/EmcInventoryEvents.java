package com.skallistey.equivalentintegrations.emc;

import moze_intel.projecte.api.event.EMCRemapEvent;
import moze_intel.projecte.api.event.PlayerKnowledgeChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.skallistey.equivalentintegrations.EquivalentIntegrationsReforged;

@Mod.EventBusSubscriber(modid = EquivalentIntegrationsReforged.MOD_ID)
public final class EmcInventoryEvents {
    private EmcInventoryEvents() {}

    @SubscribeEvent
    public static void onKnowledgeChanged(PlayerKnowledgeChangeEvent event) {
        VirtualEmcItemHandler.invalidateOwner(event.getPlayerUUID());
    }

    @SubscribeEvent
    public static void onEmcRemapped(EMCRemapEvent event) {
        VirtualEmcItemHandler.invalidateAll();
    }
}
