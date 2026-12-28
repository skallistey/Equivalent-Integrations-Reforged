package com.skallistey.equivalentintegrations.network;

import java.util.function.Supplier;
import com.skallistey.equivalentintegrations.block.TransmutationGeneratorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ToggleGeneratorPacket {
    private final BlockPos pos;
    private final boolean enabled;

    public ToggleGeneratorPacket(BlockPos pos, boolean enabled) {
        this.pos = pos;
        this.enabled = enabled;
    }

    public static void encode(ToggleGeneratorPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeBoolean(packet.enabled);
    }

    public static ToggleGeneratorPacket decode(FriendlyByteBuf buffer) {
        return new ToggleGeneratorPacket(buffer.readBlockPos(), buffer.readBoolean());
    }

    public static void handle(ToggleGeneratorPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !player.level.hasChunkAt(packet.pos) || player.distanceToSqr(packet.pos.getX() + 0.5D,
                    packet.pos.getY() + 0.5D, packet.pos.getZ() + 0.5D) > 64.0D) return;
            if (player.level.getBlockEntity(packet.pos) instanceof TransmutationGeneratorBlockEntity generator
                    && generator.canAccess(player.getUUID())) {
                generator.setGenerationEnabled(packet.enabled);
            }
        });
        context.setPacketHandled(true);
    }
}