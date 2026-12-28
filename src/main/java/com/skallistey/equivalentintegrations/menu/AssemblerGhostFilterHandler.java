package com.skallistey.equivalentintegrations.menu;

import com.skallistey.equivalentintegrations.item.ConjurationAssemblerItem;
import com.skallistey.equivalentintegrations.registry.ModContent;
import com.skallistey.equivalentintegrations.emc.ProjectEEmcAdapter;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

/** One-slot ghost handler: inserting copies a valid filter into the held assembler. */
public final class AssemblerGhostFilterHandler implements IItemHandler {
    private final Inventory inventory;
    private final int assemblerSlot;

    public AssemblerGhostFilterHandler(Inventory inventory, int assemblerSlot) {
        this.inventory = inventory;
        this.assemblerSlot = assemblerSlot;
    }

    private ItemStack assembler() {
        return inventory.getItem(assemblerSlot);
    }

    @Override public int getSlots() { return 1; }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot == 0 ? ConjurationAssemblerItem.getFilter(assembler()) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != 0 || !isItemValid(slot, stack)) return stack;
        if (!simulate) {
            if (!ConjurationAssemblerItem.setFilter(assembler(), stack)) return stack;
            inventory.setChanged();
        }
        return ItemStack.EMPTY;
    }

    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
    @Override public int getSlotLimit(int slot) { return slot == 0 ? 1 : 0; }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && !stack.isEmpty()
                && stack.getItem() != ModContent.CONJURATION_ASSEMBLER.get()
                && ProjectEEmcAdapter.hasValue(stack)
                && !stack.hasTag() && !stack.isDamaged();
    }
}