package com.skallistey.equivalentintegrations.block;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import com.skallistey.equivalentintegrations.emc.EmcService;
import com.skallistey.equivalentintegrations.item.SoulboundTalismanItem;
import com.skallistey.equivalentintegrations.registry.ModContent;
import com.skallistey.equivalentintegrations.config.ModCommonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.ItemStackHandler;

/** Persistent EMC-to-Forge-Energy generator. */
public final class TransmutationGeneratorBlockEntity extends BlockEntity {
    private static final String OWNER_TAG = "Owner";
    private UUID owner;
    private boolean generationEnabled;
    private int powerPerTick = 10;
    private int storedEnergy;
    private BigInteger emcBatch = BigInteger.ZERO;
    private BigInteger emcSpent = BigInteger.ZERO;
    private int ticksRemaining;
    private int ticksSinceSync;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == 0) setOwner(SoulboundTalismanItem.getOwner(getStackInSlot(0)));
        }

        @Override
        public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
            if (slot == 0) return stack.getItem() == ModContent.SOULBOUND_TALISMAN.get()
                    && SoulboundTalismanItem.isBound(stack);
            if (slot == 1) return stack.getItem() == ModContent.EFFICIENCY_CATALYST.get();
            return false;
        }
    };

    private final IEnergyStorage energyStorage = new IEnergyStorage() {
        @Override public int receiveEnergy(int maxReceive, boolean simulate) { return 0; }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            int extracted = Math.min(Math.max(0, maxExtract), storedEnergy);
            if (!simulate && extracted > 0) {
                storedEnergy -= extracted;
                setChanged();
            }
            return extracted;
        }
        @Override public int getEnergyStored() { return storedEnergy; }
        @Override public int getMaxEnergyStored() { return Math.max(2000, powerPerTick * 200); }
        @Override public boolean canExtract() { return true; }
        @Override public boolean canReceive() { return false; }
    };
    private LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energyStorage);

    public TransmutationGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.TRANSMUTATION_GENERATOR_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getInventory() { return inventory; }
    @Nullable public UUID getOwner() { return owner; }
    public boolean canAccess(UUID playerId) { return owner == null || owner.equals(playerId); }
    public boolean isGenerationEnabled() { return generationEnabled; }
    public int getPowerPerTick() { return powerPerTick; }
    public int getStoredEnergy() { return storedEnergy; }

    public void setOwner(@Nullable UUID playerId) {
        if (!Objects.equals(owner, playerId)) {
            refundUnusedEmc();
            owner = playerId;
            generationEnabled = false;
            setChanged();
            sync();
        }
    }

    public void setGenerationEnabled(boolean enabled) {
        if (generationEnabled != enabled) {
            if (!enabled) refundUnusedEmc();
            generationEnabled = enabled && owner != null;
            setChanged();
            sync();
        }
    }

    public boolean setPowerPerTick(int value) {
        if (value <= 0 || value >= 50000) return false;
        powerPerTick = value;
        setChanged();
        sync();
        return true;
    }

    private BigInteger calculateBatchCost() {
        int catalystCount = inventory.getStackInSlot(1).getCount();
        double catalystEfficiency = switch (Math.min(catalystCount, 4)) {
            case 0 -> 0.5D;
            case 1 -> 1.0D;
            case 2 -> 2.0D;
            case 3 -> 3.0D;
            default -> 4.0D;
        };
        double efficiency = Math.max(0.01D, catalystEfficiency / ModCommonConfig.GENERATOR_EMC_MULTIPLIER.get());
        return BigDecimal.valueOf(powerPerTick * 20.0D / efficiency)
                .setScale(0, RoundingMode.CEILING).toBigIntegerExact();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  TransmutationGeneratorBlockEntity generator) {
        if (level.isClientSide) return;
        generator.generateEnergy();
        generator.pushEnergyToNeighbours();
        if (++generator.ticksSinceSync >= 10) {
            generator.ticksSinceSync = 0;
            generator.sync();
        }
    }

    private void generateEnergy() {
        if (!generationEnabled || owner == null || level == null || level.getServer() == null) return;
        if (storedEnergy >= energyStorage.getMaxEnergyStored()) return;

        if (ticksRemaining <= 0) {
            emcBatch = calculateBatchCost();
            if (!EmcService.withdraw(level.getServer(), owner, emcBatch)) {
                emcBatch = BigInteger.ZERO;
                emcSpent = BigInteger.ZERO;
                return;
            }
            emcSpent = BigInteger.ZERO;
            ticksRemaining = 20;
        }

        int ticksCompleted = 21 - ticksRemaining;
        BigInteger targetSpent = emcBatch.multiply(BigInteger.valueOf(ticksCompleted))
                .add(BigInteger.valueOf(19)).divide(BigInteger.valueOf(20));
        targetSpent.subtract(emcSpent); // Charge the proportional part of this batch for the completed tick.
        emcSpent = targetSpent;
        ticksRemaining--;

        int available = energyStorage.getMaxEnergyStored() - storedEnergy;
        storedEnergy += Math.min(powerPerTick, available);
        // Keep the original batch total stable; emcSpent tracks the cumulative charge.

        if (ticksRemaining == 0) {
            emcBatch = BigInteger.ZERO;
            emcSpent = BigInteger.ZERO;
        }
        setChanged();
    }

    private void pushEnergyToNeighbours() {
        if (level == null || level.isClientSide || storedEnergy <= 0) return;
        for (Direction direction : Direction.values()) {
            if (storedEnergy <= 0) break;
            BlockPos target = worldPosition.relative(direction);
            BlockEntity neighbour = level.getBlockEntity(target);
            if (neighbour != null) {
                neighbour.getCapability(CapabilityEnergy.ENERGY, direction.getOpposite()).ifPresent(handler -> {
                    int accepted = handler.receiveEnergy(storedEnergy, false);
                    if (accepted > 0) {
                        storedEnergy -= accepted;
                        setChanged();
                    }
                });
            }
        }
    }

    private void refundUnusedEmc() {
        if (owner != null && level != null && level.getServer() != null && emcBatch.signum() > 0) {
            EmcService.deposit(level.getServer(), owner, emcBatch.subtract(emcSpent).max(BigInteger.ZERO));
        }
        emcBatch = BigInteger.ZERO;
        emcSpent = BigInteger.ZERO;
        ticksRemaining = 0;
    }

    public void onMachineRemoved() {
        refundUnusedEmc();
    }

    private void sync() {
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        if (owner != null) tag.putUUID(OWNER_TAG, owner);
        tag.putBoolean("GenerationEnabled", generationEnabled);
        tag.putInt("PowerPerTick", powerPerTick);
        tag.putInt("StoredEnergy", storedEnergy);
        tag.putString("EmcBatch", emcBatch.toString());
        tag.putString("EmcSpent", emcSpent.toString());
        tag.putInt("TicksRemaining", ticksRemaining);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("Inventory"));
        owner = SoulboundTalismanItem.getOwner(inventory.getStackInSlot(0));
        generationEnabled = tag.getBoolean("GenerationEnabled") && owner != null;
        int loadedPower = tag.getInt("PowerPerTick");
        powerPerTick = loadedPower > 0 && loadedPower < 50000 ? loadedPower : 10;
        storedEnergy = Math.max(0, tag.getInt("StoredEnergy"));
        emcBatch = parseNonNegative(tag.getString("EmcBatch"));
        emcSpent = parseNonNegative(tag.getString("EmcSpent"));
        ticksRemaining = Math.max(0, Math.min(20, tag.getInt("TicksRemaining")));
        if (emcSpent.compareTo(emcBatch) > 0) emcSpent = emcBatch;
        if (ticksRemaining == 0) {
            emcBatch = BigInteger.ZERO;
            emcSpent = BigInteger.ZERO;
        }
    }

    private static BigInteger parseNonNegative(String value) {
        try {
            BigInteger parsed = new BigInteger(value);
            return parsed.signum() < 0 ? BigInteger.ZERO : parsed;
        } catch (NumberFormatException ignored) {
            return BigInteger.ZERO;
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == CapabilityEnergy.ENERGY) return energyCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        energyCapability = LazyOptional.of(() -> energyStorage);
    }

    @Override
    public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}