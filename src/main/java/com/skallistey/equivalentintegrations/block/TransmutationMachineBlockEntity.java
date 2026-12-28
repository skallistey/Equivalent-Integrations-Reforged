package com.skallistey.equivalentintegrations.block;

import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import com.skallistey.equivalentintegrations.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

/** Persistent inventory and owner identity shared by the Chamber and Disassembler. */
public final class TransmutationMachineBlockEntity extends BlockEntity {
    private static final String OWNER_TAG = "Owner";
    private UUID owner;

    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }

        @Override
        public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
            if (slot == 2 && getBlockState().getBlock() instanceof TransmutationMachineBlock block
                    && block.getKind() == TransmutationMachineBlock.MachineKind.DISASSEMBLER) return false;
            return true;
        }
    };

    public TransmutationMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TRANSMUTATION_MACHINE.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    @Nullable public UUID getOwner() { return owner; }
    public boolean hasOwner() { return owner != null; }
    public boolean canAccess(UUID playerId) { return owner == null || owner.equals(playerId); }

    public void setOwner(@Nullable UUID playerId) {
        if (!Objects.equals(owner, playerId)) {
            owner = playerId;
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        if (owner != null) tag.putUUID(OWNER_TAG, owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        owner = tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
}