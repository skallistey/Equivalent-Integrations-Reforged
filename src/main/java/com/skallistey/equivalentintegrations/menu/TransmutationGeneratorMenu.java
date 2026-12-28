package com.skallistey.equivalentintegrations.menu;

import com.skallistey.equivalentintegrations.block.TransmutationGeneratorBlockEntity;
import com.skallistey.equivalentintegrations.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public final class TransmutationGeneratorMenu extends AbstractContainerMenu {
    private final TransmutationGeneratorBlockEntity generator;
    private final BlockPos pos;

    public TransmutationGeneratorMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, (TransmutationGeneratorBlockEntity) playerInventory.player.level
                .getBlockEntity(data.readBlockPos()));
    }

    public TransmutationGeneratorMenu(int id, Inventory playerInventory, TransmutationGeneratorBlockEntity generator) {
        super(ModContent.TRANSMUTATION_GENERATOR_MENU.get(), id);
        this.generator = generator;
        this.pos = generator.getBlockPos();

        addSlot(new SlotItemHandler(generator.getInventory(), 0, 29, 27));
        addSlot(new SlotItemHandler(generator.getInventory(), 1, 61, 27));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 11 + column * 18, 71 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 11 + column * 18, 129));
        }
    }

    public TransmutationGeneratorBlockEntity getGenerator() { return generator; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack result = source.copy();
        boolean moved = index < 2
                ? moveItemStackTo(source, 2, slots.size(), true)
                : moveItemStackTo(source, 0, 2, false);
        if (!moved) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, source);
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return !generator.isRemoved() && generator.canAccess(player.getUUID())
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D
                && player.level.getBlockEntity(pos) == generator;
    }
}
