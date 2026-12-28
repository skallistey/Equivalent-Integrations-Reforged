package com.skallistey.equivalentintegrations.block;

import java.util.Objects;
import java.util.UUID;
import java.math.BigInteger;
import javax.annotation.Nullable;
import com.skallistey.equivalentintegrations.registry.ModContent;
import com.skallistey.equivalentintegrations.emc.VirtualEmcItemHandler;
import com.skallistey.equivalentintegrations.item.SoulboundTalismanItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.capabilities.Capability;

/** Persistent inventory and owner identity shared by the Chamber and Disassembler. */
public final class TransmutationMachineBlockEntity extends BlockEntity {
    private static final String OWNER_TAG = "Owner";
    private UUID owner;
    private boolean forbidNbt;
    private boolean forbidDamaged;
    private VirtualEmcItemHandler virtualHandler;
    private LazyOptional<IItemHandler> virtualCapability = LazyOptional.empty();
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

    private LazyOptional<IItemHandler> internalCapability = LazyOptional.of(() -> inventory);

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
        if (virtualHandler != null) virtualHandler.invalidateKnowledge();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public int getEfficiencyThreshold() {
        return getEfficiencyThreshold(inventory.getStackInSlot(2).getCount());
    }

    public static int getEfficiencyThreshold(int catalystCount) {
        if (catalystCount > 3) return Integer.MAX_VALUE;
        return (int) (10 * Math.pow(10, catalystCount));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            if (side == null) return internalCapability.cast();
            if (level == null || level.isClientSide || owner == null) return LazyOptional.empty();
            if (virtualHandler == null) {
                virtualHandler = new VirtualEmcItemHandler(this, owner);
                virtualCapability = LazyOptional.of(() -> virtualHandler);
            }
            return virtualCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        if (virtualHandler != null) virtualHandler.close();
        virtualHandler = null;
        virtualCapability.invalidate();
        internalCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        virtualCapability = LazyOptional.empty();
        internalCapability = LazyOptional.of(() -> inventory);
    }

    public void setOwner(@Nullable UUID playerId) {
        if (!Objects.equals(owner, playerId)) {
            if (virtualHandler != null) virtualHandler.close();
            virtualHandler = null;
            virtualCapability.invalidate();
            virtualCapability = LazyOptional.empty();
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