package com.skallistey.equivalentintegrations.network;

import java.util.function.Supplier;
import com.skallistey.equivalentintegrations.item.ConjurationAssemblerItem;
import com.skallistey.equivalentintegrations.menu.ConjurationAssemblerMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ClearAssemblerFilterPacket {
    private final int assemblerSlot;

    public ClearAssemblerFilterPacket(int assemblerSlot) {
        this.assemblerSlot = assemblerSlot;
    }

    public static void encode(ClearAssemblerFilterPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.assemblerSlot);
    }

    public static ClearAssemblerFilterPacket decode(FriendlyByteBuf buffer) {
        return new ClearAssemblerFilterPacket(buffer.readVarInt());
    }

    public static void handle(ClearAssemblerFilterPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !(player.containerMenu instanceof ConjurationAssemblerMenu menu)
                    || menu.getAssemblerSlot() != packet.assemblerSlot || !menu.stillValid(player)) return;
            ConjurationAssemblerItem.clearFilter(menu.getAssembler());
            player.getInventory().setChanged();
        });
        context.setPacketHandled(true);
    }
}