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
import net.minecraft.world.item.ItemStack;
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

        // Original Equivalent Integrations slot coordinates (182x154 GUI).
        addSlot(new SlotItemHandler(machine.getInventory(), 0, 47, 32));
        addSlot(new SlotItemHandler(machine.getInventory(), 1, 101, 32));
        if (machine.getBlockState().getBlock() instanceof TransmutationMachineBlock block
                && block.getKind() == TransmutationMachineBlock.MachineKind.CHAMBER) {
            addSlot(new SlotItemHandler(machine.getInventory(), 2, 119, 32));
        }

        addPlayerInventory(playerInventory);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 11 + column * 18, 71 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 11 + column * 18, 129));
        }
    }

    public TransmutationMachineBlockEntity getMachine() { return machine; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        int machineSlots = machine.getBlockState().getBlock() instanceof TransmutationMachineBlock block
                && block.getKind() == TransmutationMachineBlock.MachineKind.DISASSEMBLER ? 2 : 3;
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack result = source.copy();
        boolean moved = index < machineSlots
                ? moveItemStackTo(source, machineSlots, slots.size(), true)
                : moveItemStackTo(source, 0, machineSlots, false);
        if (!moved) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine.isRemoved() || !machine.canAccess(player.getUUID()) || player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D) > 64.0D) return false;
        return player.level.getBlockState(pos).getBlock() instanceof TransmutationMachineBlock;
    }
}
