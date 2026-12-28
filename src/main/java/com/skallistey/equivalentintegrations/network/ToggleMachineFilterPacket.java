package com.skallistey.equivalentintegrations.network;

import java.util.function.Supplier;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public final class ToggleMachineFilterPacket {
    private final BlockPos pos;
    private final int filter;
    private final boolean enabled;

    public ToggleMachineFilterPacket(BlockPos pos, int filter, boolean enabled) {
        this.pos = pos;
        this.filter = filter;
        this.enabled = enabled;
    }

    public static void encode(ToggleMachineFilterPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.pos);
        buffer.writeVarInt(packet.filter);
        buffer.writeBoolean(packet.enabled);
    }

    public static ToggleMachineFilterPacket decode(FriendlyByteBuf buffer) {
        return new ToggleMachineFilterPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readBoolean());
    }

    public static void handle(ToggleMachineFilterPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || packet.filter < 0 || packet.filter > 1
                    || player.distanceToSqr(packet.pos.getX() + 0.5D, packet.pos.getY() + 0.5D,
                    packet.pos.getZ() + 0.5D) > 64.0D) return;
            if (player.level.getBlockEntity(packet.pos) instanceof TransmutationMachineBlockEntity machine
                    && machine.canAccess(player.getUUID())) {
                if (packet.filter == 0) machine.setForbidNbt(packet.enabled);
                else machine.setForbidDamaged(packet.enabled);
            }
        });
        context.setPacketHandled(true);
    }
}