package com.skallistey.equivalentintegrations.emc;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.event.PlayerAttemptLearnEvent;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.utils.EMCHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlock;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlockEntity;
import com.skallistey.equivalentintegrations.config.ModCommonConfig;

/**
 * Thin Forge inventory adapter over ProjectE's own transmutation inventory.
 *
 * <p>The only retained data is the slot-to-knowledge index required by
 * IItemHandler's indexed API. EMC values and available EMC are never cached:
 * every display and transaction reads the live ProjectE transmutation state.</p>
 */
public final class VirtualEmcItemHandler implements IItemHandler {
    private static final int EMPTY_COMPATIBILITY_SLOTS = 64;
    private static final Map<UUID, Set<VirtualEmcItemHandler>> INSTANCES = new HashMap<>();

    private final TransmutationMachineBlockEntity machine;
    private final UUID owner;
    private List<ItemInfo> knowledgeIndex = new ArrayList<>();
    private boolean knowledgeIndexDirty = true;

    public VirtualEmcItemHandler(TransmutationMachineBlockEntity machine, UUID owner) {
        this.machine = machine;
        this.owner = owner;
        INSTANCES.computeIfAbsent(owner, ignored -> new HashSet<>()).add(this);
    }

    public void invalidateKnowledge() {
        knowledgeIndexDirty = true;
    }

    public void close() {
        Set<VirtualEmcItemHandler> handlers = INSTANCES.get(owner);
        if (handlers != null) {
            handlers.remove(this);
            if (handlers.isEmpty()) INSTANCES.remove(owner);
        }
    }

    public static void invalidateOwner(UUID owner) {
        Set<VirtualEmcItemHandler> handlers = INSTANCES.get(owner);
        if (handlers != null) handlers.forEach(VirtualEmcItemHandler::invalidateKnowledge);
    }

    public static void invalidateAll() {
        INSTANCES.values().forEach(handlers -> handlers.forEach(VirtualEmcItemHandler::invalidateKnowledge));
    }

    private IKnowledgeProvider provider() {
        return ProjectEAPI.getTransmutationProxy().getKnowledgeProviderFor(owner);
    }

    private void refreshKnowledgeIndex() {
        if (!knowledgeIndexDirty) return;
        knowledgeIndexDirty = false;

        List<ItemInfo> refreshed = new ArrayList<>();
        for (ItemInfo info : provider().getKnowledge()) {
            ItemStack stack = info.createStack();
            if (stack.isEmpty() || !EMCHelper.doesItemHaveEmc(stack)) continue;
            if (machine.isForbidNbt() && info.hasNBT()) continue;
            if (machine.isForbidDamaged() && stack.isDamaged()) continue;
            refreshed.add(info);
        }
        // IItemHandler exposes numeric slots, so a stable index is unavoidable.
        // Keep only item identities here; ProjectE remains authoritative for EMC.
        refreshed.sort(Comparator
                .comparing((ItemInfo info) -> ForgeRegistries.ITEMS.getKey(info.getItem()).toString())
                .thenComparing(info -> String.valueOf(info.getNBT())));
        knowledgeIndex = refreshed;
    }

    private boolean canExport() {
        return machine.getBlockState().getBlock() instanceof TransmutationMachineBlock block
                && block.getKind() == TransmutationMachineBlock.MachineKind.CHAMBER;
    }

    private boolean allowedByMachine(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return !(machine.isForbidNbt() && tag != null && !tag.isEmpty())
                && !(machine.isForbidDamaged() && stack.isDamaged());
    }

    private MinecraftServer server() {
        return machine.getLevel() == null ? null : machine.getLevel().getServer();
    }

    private ServerPlayer onlineOwner() {
        MinecraftServer server = server();
        return server == null ? null : server.getPlayerList().getPlayer(owner);
    }

    private TransmutationInventory transmutation(ServerPlayer player) {
        // This is the same ProjectE inventory used by its Transmutation Table.
        // It includes EMC stored in Klein Stars and applies ProjectE sync behavior.
        return new TransmutationInventory(player);
    }

    @Override
    public int getSlots() {
        refreshKnowledgeIndex();
        return knowledgeIndex.size() + EMPTY_COMPATIBILITY_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (!canExport()) return ItemStack.EMPTY;
        refreshKnowledgeIndex();
        if (slot < 0 || slot >= knowledgeIndex.size()) return ItemStack.EMPTY;

        ServerPlayer player = onlineOwner();
        if (player == null) return ItemStack.EMPTY;

        ItemStack result = knowledgeIndex.get(slot).createStack();
        long itemEmc = EMCHelper.getEmcValue(result);
        if (itemEmc <= 0) return ItemStack.EMPTY;

        BigInteger available = transmutation(player).getAvailableEmc();
        int count = available.divide(BigInteger.valueOf(itemEmc))
                .min(BigInteger.valueOf(result.getMaxStackSize()))
                .min(BigInteger.valueOf(ModCommonConfig.MAXIMUM_EXPOSED_STACK_SIZE.get()))
                .intValue();
        if (count <= 0) return ItemStack.EMPTY;
        result.setCount(count);
        return result;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || slot < 0 || slot >= getSlots() || !allowedByMachine(stack)
                || !EMCHelper.doesItemHaveEmc(stack)) return stack;

        ServerPlayer player = onlineOwner();
        if (player == null) return stack;

        ItemStack single = single(stack);
        ItemInfo persistent = ProjectEEmcAdapter.getPersistentInfo(single);
        IKnowledgeProvider knowledge = provider();
        boolean known = knowledge.hasKnowledge(persistent);
        boolean canLearn = !machine.getInventory().getStackInSlot(1).isEmpty();
        if (!known && !canLearn) return stack;

        long sellValue = EMCHelper.getEmcSellValue(stack);
        BigInteger credit = BigInteger.valueOf(sellValue).multiply(BigInteger.valueOf(stack.getCount()));

        if (simulate) {
            if (!known) {
                PlayerAttemptLearnEvent event = new PlayerAttemptLearnEvent(player,
                        ItemInfo.fromStack(single), persistent);
                if (MinecraftForge.EVENT_BUS.post(event)) return stack;
            }
            return ItemStack.EMPTY;
        }

        TransmutationInventory table = transmutation(player);
        // Reuse ProjectE's exact learning event, persistent-NBT normalization,
        // knowledge mutation, Klein Star charging and EMC synchronization.
        table.handleKnowledge(single);
        table.addEmc(credit);
        if (!known) invalidateKnowledge();
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!canExport() || amount <= 0) return ItemStack.EMPTY;
        refreshKnowledgeIndex();
        if (slot < 0 || slot >= knowledgeIndex.size()) return ItemStack.EMPTY;

        ServerPlayer player = onlineOwner();
        if (player == null) return ItemStack.EMPTY;

        ItemStack desired = knowledgeIndex.get(slot).createStack();
        if (!allowedByMachine(desired)) return ItemStack.EMPTY;
        long itemEmc = EMCHelper.getEmcValue(desired);
        if (itemEmc <= 0) return ItemStack.EMPTY;

        TransmutationInventory table = transmutation(player);
        BigInteger available = table.getAvailableEmc();
        BigInteger unitValue = BigInteger.valueOf(itemEmc);
        int count = Math.min(amount, desired.getMaxStackSize());
        count = Math.min(count, ModCommonConfig.MAXIMUM_EXPOSED_STACK_SIZE.get());
        count = Math.min(count, available.divide(unitValue).min(BigInteger.valueOf(Integer.MAX_VALUE)).intValue());

        // Preserve the chamber's efficiency surcharge, but never create an item
        // unless the full ProjectE EMC cost (including the surcharge) is payable.
        while (count > 0) {
            BigInteger baseCost = unitValue.multiply(BigInteger.valueOf(count));
            BigInteger surcharge = baseCost.compareTo(BigInteger.valueOf(machine.getEfficiencyThreshold())) >= 0
                    ? BigInteger.valueOf(count) : BigInteger.ZERO;
            if (baseCost.add(surcharge).compareTo(available) <= 0) break;
            count--;
        }
        if (count <= 0) return ItemStack.EMPTY;

        BigInteger baseCost = unitValue.multiply(BigInteger.valueOf(count));
        BigInteger surcharge = baseCost.compareTo(BigInteger.valueOf(machine.getEfficiencyThreshold())) >= 0
                ? BigInteger.valueOf(count) : BigInteger.ZERO;
        BigInteger totalCost = baseCost.add(surcharge);

        if (!simulate) {
            // ProjectE performs the actual withdrawal and drains Klein Stars
            // using the same rules as its Transmutation Table.
            table.removeEmc(totalCost);
        }

        ItemStack result = desired.copy();
        result.setCount(count);
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        refreshKnowledgeIndex();
        return slot >= 0 && slot < knowledgeIndex.size() + EMPTY_COMPATIBILITY_SLOTS
                ? ModCommonConfig.MAXIMUM_EXPOSED_STACK_SIZE.get() : 0;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= getSlots() || !allowedByMachine(stack)
                || !EMCHelper.doesItemHaveEmc(stack)) {
            return false;
        }
        return provider().hasKnowledge(ProjectEEmcAdapter.getPersistentInfo(single(stack)))
                || !machine.getInventory().getStackInSlot(1).isEmpty();
    }

    private static ItemStack single(ItemStack stack) {
        ItemStack result = stack.copy();
        result.setCount(1);
        return result;
    }
}
