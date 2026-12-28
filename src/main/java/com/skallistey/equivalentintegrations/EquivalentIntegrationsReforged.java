package com.skallistey.equivalentintegrations;

import com.skallistey.equivalentintegrations.registry.ModContent;
import com.skallistey.equivalentintegrations.network.ModNetwork;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(EquivalentIntegrationsReforged.MOD_ID)
public final class EquivalentIntegrationsReforged {
    public static final String MOD_ID = "equivalentintegrations";

    public EquivalentIntegrationsReforged() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModContent.register(modEventBus);
        ModNetwork.register();
    }
}
