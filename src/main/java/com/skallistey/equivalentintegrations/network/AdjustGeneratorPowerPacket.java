package com.skallistey.equivalentintegrations.network;

import java.util.function.Supplier;
import com.skallistey.equivalentintegrations.block.TransmutationGeneratorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class AdjustGeneratorPowerPacket {
    private final BlockPos pos;
    private final int delta;

    public AdjustGeneratorPowerPacket(BlockPos pos, int delta) {
        this.pos = pos;
        this.delta = delta;
    }

    public static void encode(AdjustGeneratorPowerPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeVarInt(packet.delta);
    }

    public static AdjustGeneratorPowerPacket decode(FriendlyByteBuf buffer) {
        return new AdjustGeneratorPowerPacket(buffer.readBlockPos(), buffer.readVarInt());
    }

    public static void handle(AdjustGeneratorPowerPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || Math.abs(packet.delta) > 2500 || !player.level.hasChunkAt(packet.pos)
                    || player.distanceToSqr(packet.pos.getX() + 0.5D, packet.pos.getY() + 0.5D,
                    packet.pos.getZ() + 0.5D) > 64.0D) return;
            if (player.level.getBlockEntity(packet.pos) instanceof TransmutationGeneratorBlockEntity generator
                    && generator.canAccess(player.getUUID())) {
                generator.setPowerPerTick(generator.getPowerPerTick() + packet.delta);
            }
        });
        context.setPacketHandled(true);
    }
}
