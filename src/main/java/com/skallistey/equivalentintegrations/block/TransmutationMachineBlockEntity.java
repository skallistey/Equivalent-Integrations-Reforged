package com.skallistey.equivalentintegrations.block;

import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import com.skallistey.equivalentintegrations.registry.ModContent;
import com.skallistey.equivalentintegrations.item.SoulboundTalismanItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;

/** Persistent inventory and owner identity shared by the Chamber and Disassembler. */
public final class TransmutationMachineBlockEntity extends BlockEntity {
    private static final String OWNER_TAG = "Owner";
    private UUID owner;
    private boolean forbidNbt;
    private boolean forbidDamaged;

    private final ItemStackHandler inventory = new ItemStackHandler(3) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == 0) setOwner(SoulboundTalismanItem.getOwner(getStackInSlot(0)));
        }

        @Override
        public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
            if (slot == 0) return stack.getItem() == ModContent.SOULBOUND_TALISMAN.get()
                    && SoulboundTalismanItem.isBound(stack);
            if (slot == 1) return stack.getItem() == ModContent.ALCHEMICAL_ALGORITHMS.get();
            if (slot == 2) {
                return getBlockState().getBlock() instanceof TransmutationMachineBlock block
                        && block.getKind() == TransmutationMachineBlock.MachineKind.CHAMBER
                        && stack.getItem() == ModContent.EFFICIENCY_CATALYST.get();
            }
            return false;
        }
    };

    public TransmutationMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TRANSMUTATION_MACHINE.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    @Nullable public UUID getOwner() { return owner; }
    public boolean hasOwner() { return owner != null; }
    public boolean canAccess(UUID playerId) { return owner == null || owner.equals(playerId); }
    public boolean isForbidNbt() { return forbidNbt; }
    public boolean isForbidDamaged() { return forbidDamaged; }

    public void setForbidNbt(boolean value) {
        if (forbidNbt != value) {
            forbidNbt = value;
            setChanged();
            sync();
        }
    }

    public void setForbidDamaged(boolean value) {
        if (forbidDamaged != value) {
            forbidDamaged = value;
            setChanged();
            sync();
        }
    }

    private void sync() {
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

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
        tag.putBoolean("ForbidNbt", forbidNbt);
        tag.putBoolean("ForbidDamaged", forbidDamaged);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        owner = SoulboundTalismanItem.getOwner(inventory.getStackInSlot(0));
        forbidNbt = tag.getBoolean("ForbidNbt");
        forbidDamaged = tag.getBoolean("ForbidDamaged");
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}