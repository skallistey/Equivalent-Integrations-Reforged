package com.skallistey.equivalentintegrations.network;

import java.util.function.Supplier;
import com.skallistey.equivalentintegrations.item.ConjurationAssemblerItem;
import com.skallistey.equivalentintegrations.menu.ConjurationAssemblerMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class SetAssemblerColorPacket {
    private final int assemblerSlot;
    private final int color;

    public SetAssemblerColorPacket(int assemblerSlot, int color) {
        this.assemblerSlot = assemblerSlot;
        this.color = color;
    }

    public static void encode(SetAssemblerColorPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.assemblerSlot);
        buffer.writeVarInt(packet.color);
    }

    public static SetAssemblerColorPacket decode(FriendlyByteBuf buffer) {
        return new SetAssemblerColorPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(SetAssemblerColorPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || packet.color < 0 || packet.color > 15
                    || !(player.containerMenu instanceof ConjurationAssemblerMenu menu)
                    || menu.getAssemblerSlot() != packet.assemblerSlot || !menu.stillValid(player)) return;
            ConjurationAssemblerItem.setColor(menu.getAssembler(), packet.color);
            player.getInventory().setChanged();
        });
        context.setPacketHandled(true);
    }
}