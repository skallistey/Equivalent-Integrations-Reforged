package com.skallistey.equivalentintegrations.client;

import com.skallistey.equivalentintegrations.EquivalentIntegrationsReforged;
import com.skallistey.equivalentintegrations.registry.ModContent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.DyeColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = EquivalentIntegrationsReforged.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModContent.TRANSMUTATION_MACHINE_MENU.get(), TransmutationMachineScreen::new);
            MenuScreens.register(ModContent.TRANSMUTATION_GENERATOR_MENU.get(), TransmutationGeneratorScreen::new);
            MenuScreens.register(ModContent.CONJURATION_ASSEMBLER_MENU.get(), ConjurationAssemblerScreen::new);
            Minecraft.getInstance().getItemColors().register((stack, tintIndex) ->
                    tintIndex == 0 ? DyeColor.byId(
                            com.skallistey.equivalentintegrations.item.ConjurationAssemblerItem.getColor(stack)
                    ).getTextColor() : -1, ModContent.CONJURATION_ASSEMBLER.get());
        });
    }
}