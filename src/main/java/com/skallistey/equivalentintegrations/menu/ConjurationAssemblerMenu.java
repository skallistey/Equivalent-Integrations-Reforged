package com.skallistey.equivalentintegrations.menu;

import com.skallistey.equivalentintegrations.item.ConjurationAssemblerItem;
import com.skallistey.equivalentintegrations.registry.ModContent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public final class ConjurationAssemblerMenu extends AbstractContainerMenu {
    private final Inventory playerInventory;
    private final int assemblerSlot;
    private final AssemblerGhostFilterHandler filterHandler;

    public ConjurationAssemblerMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readVarInt());
    }

    public ConjurationAssemblerMenu(int id, Inventory inventory, int assemblerSlot) {
        super(ModContent.CONJURATION_ASSEMBLER_MENU.get(), id);
        this.playerInventory = inventory;
        this.assemblerSlot = assemblerSlot;
        this.filterHandler = new AssemblerGhostFilterHandler(inventory, assemblerSlot);

        addSlot(new SlotItemHandler(filterHandler, 0, 118, 35));
        addPlayerInventory(inventory);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int slotIndex = column + row * 9 + 9;
                addPlayerSlot(inventory, slotIndex, 8 + column * 18, 140 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            addPlayerSlot(inventory, column, 8 + column * 18, 198);
        }
    }

    private void addPlayerSlot(Inventory inventory, int slotIndex, int x, int y) {
        if (slotIndex == assemblerSlot) {
            addSlot(new Slot(inventory, slotIndex, x, y) {
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        } else {
            addSlot(new Slot(inventory, slotIndex, x, y));
        }
    }

    public int getAssemblerSlot() { return assemblerSlot; }
    public ItemStack getAssembler() { return playerInventory.getItem(assemblerSlot); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index <= 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack result = source.copy();
        if (!moveItemStackTo(source, 0, 1, false)) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        if (assemblerSlot < 0 || assemblerSlot >= playerInventory.getContainerSize()) return false;
        ItemStack stack = playerInventory.getItem(assemblerSlot);
        return stack.getItem() == ModContent.CONJURATION_ASSEMBLER.get()
                && ConjurationAssemblerItem.isOwnedBy(stack, player.getUUID());
    }
}