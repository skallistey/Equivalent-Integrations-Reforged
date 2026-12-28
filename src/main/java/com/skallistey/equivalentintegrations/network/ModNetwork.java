package com.skallistey.equivalentintegrations.network;

import com.skallistey.equivalentintegrations.EquivalentIntegrationsReforged;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EquivalentIntegrationsReforged.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static boolean registered;

    private ModNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(ToggleGeneratorPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleGeneratorPacket::encode).decoder(ToggleGeneratorPacket::decode)
                .consumer(ToggleGeneratorPacket::handle).add();
        CHANNEL.messageBuilder(ToggleMachineFilterPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleMachineFilterPacket::encode).decoder(ToggleMachineFilterPacket::decode)
                .consumer(ToggleMachineFilterPacket::handle).add();
        CHANNEL.messageBuilder(SetAssemblerColorPacket.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetAssemblerColorPacket::encode).decoder(SetAssemblerColorPacket::decode)
                .consumer(SetAssemblerColorPacket::handle).add();
        CHANNEL.messageBuilder(ClearAssemblerFilterPacket.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ClearAssemblerFilterPacket::encode).decoder(ClearAssemblerFilterPacket::decode)
                .consumer(ClearAssemblerFilterPacket::handle).add();
        CHANNEL.messageBuilder(AdjustGeneratorPowerPacket.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AdjustGeneratorPowerPacket::encode).decoder(AdjustGeneratorPowerPacket::decode)
                .consumer(AdjustGeneratorPowerPacket::handle).add();
    }
}
