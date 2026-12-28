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

/** Persistent generator inventory and operating configuration. */
public final class TransmutationGeneratorBlockEntity extends BlockEntity {
    private static final String OWNER_TAG = "Owner";
    private UUID owner;
    private boolean generationEnabled;
    private int powerPerTick = 10;
    private int storedEnergy;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) { setChanged(); }
    };

    public TransmutationGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TRANSMUTATION_GENERATOR_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    @Nullable public UUID getOwner() { return owner; }
    public boolean canAccess(UUID playerId) { return owner == null || owner.equals(playerId); }

    public void setOwner(@Nullable UUID playerId) {
        if (!Objects.equals(owner, playerId)) {
            owner = playerId;
            setChanged();
            sync();
        }
    }

    public boolean isGenerationEnabled() { return generationEnabled; }

    public void setGenerationEnabled(boolean enabled) {
        if (generationEnabled != enabled) {
            generationEnabled = enabled;
            setChanged();
            sync();
        }
    }

    public int getPowerPerTick() { return powerPerTick; }
    public int getStoredEnergy() { return storedEnergy; }

    public boolean setPowerPerTick(int value) {
        if (value <= 0 || value >= 50000) return false;
        powerPerTick = value;
        setChanged();
        sync();
        return true;
    }

    private void sync() {
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        if (owner != null) tag.putUUID(OWNER_TAG, owner);
        tag.putBoolean("GenerationEnabled", generationEnabled);
        tag.putInt("PowerPerTick", powerPerTick);
        tag.putInt("StoredEnergy", storedEnergy);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        owner = tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
        generationEnabled = tag.getBoolean("GenerationEnabled");
        int loadedPower = tag.getInt("PowerPerTick");
        powerPerTick = loadedPower > 0 && loadedPower < 50000 ? loadedPower : 10;
        storedEnergy = Math.max(0, tag.getInt("StoredEnergy"));
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
}