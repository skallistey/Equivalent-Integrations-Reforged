package com.skallistey.equivalentintegrations.menu;

import com.skallistey.equivalentintegrations.block.TransmutationMachineBlock;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlockEntity;
import com.skallistey.equivalentintegrations.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraftforge.items.SlotItemHandler;

public final class TransmutationMachineMenu extends AbstractContainerMenu {
    private final TransmutationMachineBlockEntity machine;
    private final BlockPos pos;

    public TransmutationMachineMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, (TransmutationMachineBlockEntity) playerInventory.player.level
                .getBlockEntity(data.readBlockPos()));
    }

    public TransmutationMachineMenu(int id, Inventory playerInventory, TransmutationMachineBlockEntity machine) {
        super(ModContent.TRANSMUTATION_MACHINE_MENU.get(), id);
        this.machine = machine;
        this.pos = machine.getBlockPos();

        addSlot(new SlotItemHandler(machine.getInventory(), 0, 26, 35));
        addSlot(new SlotItemHandler(machine.getInventory(), 1, 80, 35));
        addSlot(new SlotItemHandler(machine.getInventory(), 2, 134, 35));

        addPlayerInventory(playerInventory);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
    }

    public TransmutationMachineBlockEntity getMachine() { return machine; }

    @Override
    public boolean stillValid(Player player) {
        if (machine.isRemoved() || player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D) > 64.0D) return false;
        return player.level.getBlockState(pos).getBlock() instanceof TransmutationMachineBlock;
    }
}