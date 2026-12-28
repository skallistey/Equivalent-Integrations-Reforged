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

/** Server-side virtual inventory backed by a player's ProjectE knowledge and EMC balance. */
public final class VirtualEmcItemHandler implements IItemHandler {
    private static final int EMPTY_COMPATIBILITY_SLOTS = 64;
    private static final Map<UUID, Set<VirtualEmcItemHandler>> INSTANCES = new HashMap<>();

    private final TransmutationMachineBlockEntity machine;
    private final UUID owner;
    private List<ItemInfo> knowledgeCache = new ArrayList<>();
    private boolean knowledgeDirty = true;
    private BigInteger cachedBalance = BigInteger.valueOf(-1);

    public VirtualEmcItemHandler(TransmutationMachineBlockEntity machine, UUID owner) {
        this.machine = machine;
        this.owner = owner;
        INSTANCES.computeIfAbsent(owner, ignored -> new HashSet<>()).add(this);
    }

    public void invalidateKnowledge() {
        knowledgeDirty = true;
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

    public static void checkExternalBalances() {
        INSTANCES.values().forEach(handlers -> handlers.forEach(VirtualEmcItemHandler::checkExternalBalance));
    }

    private void checkExternalBalance() {
        if (!balance().equals(cachedBalance)) knowledgeDirty = true;
    }

    private IKnowledgeProvider provider() {
        return ProjectEAPI.getTransmutationProxy().getKnowledgeProviderFor(owner);
    }

    private void refreshKnowledge() {
        if (!knowledgeDirty) return;
        BigInteger currentBalance = balance();
        knowledgeDirty = false;
        cachedBalance = currentBalance;
        List<ItemInfo> refreshed = new ArrayList<>();
        for (ItemInfo info : provider().getKnowledge()) {
            ItemStack stack = info.createStack();
            if (stack.isEmpty() || !ProjectEEmcAdapter.hasValue(stack)) continue;
            long emcValue = ProjectEEmcAdapter.getValue(single(stack));
            if (emcValue <= 0 || currentBalance.compareTo(BigInteger.valueOf(emcValue)) < 0) continue;
            if (machine.isForbidNbt() && info.hasNBT()) continue;
            if (machine.isForbidDamaged() && stack.isDamaged()) continue;
            refreshed.add(info);
        }
        refreshed.sort(Comparator
                .comparing((ItemInfo info) -> ForgeRegistries.ITEMS.getKey(info.getItem()).toString())
                .thenComparing(info -> String.valueOf(info.getNBT())));
        knowledgeCache = refreshed;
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

    private BigInteger balance() {
        MinecraftServer server = machine.getLevel() == null ? null : machine.getLevel().getServer();
        return server == null ? BigInteger.ZERO : EmcService.getBalance(server, owner);
    }

    @Override
    public int getSlots() {
        refreshKnowledge();
        return knowledgeCache.size() + EMPTY_COMPATIBILITY_SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        // The original Disassembler is import-only. Do not advertise virtual
        // extractable stacks to storage networks when extraction is disabled.
        if (!canExport()) return ItemStack.EMPTY;
        refreshKnowledge();
        if (slot < 0 || slot >= knowledgeCache.size()) return ItemStack.EMPTY;
        ItemStack result = knowledgeCache.get(slot).createStack();
        long value = ProjectEEmcAdapter.getValue(single(result));
        if (value <= 0) return ItemStack.EMPTY;
        BigInteger affordable = cachedBalance.divide(BigInteger.valueOf(value));
        int count = affordable.min(BigInteger.valueOf(ModCommonConfig.MAXIMUM_EXPOSED_STACK_SIZE.get())).intValue();
        if (count <= 0) return ItemStack.EMPTY;
        result.setCount(count);
        return result;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || slot < 0 || slot >= getSlots() || !allowedByMachine(stack)
                || !ProjectEEmcAdapter.hasValue(stack)) return stack;

        ItemStack single = single(stack);
        ItemInfo persistent = ProjectEEmcAdapter.getPersistentInfo(single);
        IKnowledgeProvider knowledge = provider();
        boolean known = knowledge.hasKnowledge(persistent);
        boolean canLearn = !machine.getInventory().getStackInSlot(1).isEmpty();
        MinecraftServer server = machine.getLevel() == null ? null : machine.getLevel().getServer();
        if (server == null) return stack;

        if (!known && !canLearn) return stack;

        long sellValue = ProjectEEmcAdapter.getSellValue(single);
        if (sellValue <= 0) return stack;
        BigInteger gross = BigInteger.valueOf(sellValue).multiply(BigInteger.valueOf(stack.getCount()));
        BigInteger efficiencyCost = gross.compareTo(BigInteger.valueOf(machine.getEfficiencyThreshold())) >= 0
                ? BigInteger.valueOf(stack.getCount()) : BigInteger.ZERO;
        BigInteger credit = gross.subtract(efficiencyCost).max(BigInteger.ZERO);

        ServerPlayer onlinePlayer = server.getPlayerList().getPlayer(owner);
        if (!known) {
            // ProjectE's offline provider is immutable: learning requires the owner to be online.
            if (onlinePlayer == null) return stack;
            PlayerAttemptLearnEvent event = new PlayerAttemptLearnEvent(onlinePlayer,
                    ItemInfo.fromStack(single), persistent);
            // The upstream handler fires the learn event during simulation too. This
            // keeps automation's simulated remainder consistent with the real insert.
            if (MinecraftForge.EVENT_BUS.post(event)) return stack;
            if (simulate) return ItemStack.EMPTY;
            if (!knowledge.addKnowledge(persistent)) return stack;
            knowledge.syncKnowledgeChange(onlinePlayer, persistent, true);
            invalidateKnowledge();
        } else if (simulate) {
            return ItemStack.EMPTY;
        }

        EmcService.deposit(server, owner, credit);
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (!canExport() || amount <= 0) return ItemStack.EMPTY;
        // Storage networks may poll this handler between the periodic EMC
        // invalidation ticks. Rebuild affordability from ProjectE's live
        // balance before calculating the output amount, otherwise a stale
        // cache can turn a partially affordable extraction into a total failure.
        knowledgeDirty = true;
        refreshKnowledge();
        if (slot < 0 || slot >= knowledgeCache.size()) return ItemStack.EMPTY;

        ItemStack desired = knowledgeCache.get(slot).createStack();
        if (!allowedByMachine(desired)) return ItemStack.EMPTY;
        long value = ProjectEEmcAdapter.getValue(single(desired));
        if (value <= 0) return ItemStack.EMPTY;

        BigInteger available = cachedBalance;
        // Forge IItemHandler requires each extraction result to fit within
        // the item's normal max stack size. AE2 may request a larger amount
        // and will call extractItem repeatedly (or use its simulation heuristic).
        int count = Math.min(amount, desired.getMaxStackSize());
        count = Math.min(count, ModCommonConfig.MAXIMUM_EXPOSED_STACK_SIZE.get());
        BigInteger unitValue = BigInteger.valueOf(value);
        count = Math.min(count, available.divide(unitValue).min(BigInteger.valueOf(Integer.MAX_VALUE)).intValue());

        if (count <= 0) return ItemStack.EMPTY;

        ItemStack result = desired.copy();
        result.setCount(count);
        BigInteger baseCost = unitValue.multiply(BigInteger.valueOf(count));
        BigInteger efficiencyCost = baseCost.compareTo(BigInteger.valueOf(machine.getEfficiencyThreshold()))
                >= 0 ? BigInteger.valueOf(count) : BigInteger.ZERO;

        // Match the 1.12.2 handler: first determine the number of items affordable
        // by their base EMC value, then add the efficiency surcharge. If that
        // surcharge crosses the available balance, charge the remaining balance
        // rather than reducing the number of items returned.
        BigInteger totalCost = baseCost.add(efficiencyCost).min(available);

        if (!simulate) {
            MinecraftServer server = machine.getLevel() == null ? null : machine.getLevel().getServer();
            if (server == null || !EmcService.withdraw(server, owner, totalCost)) return ItemStack.EMPTY;
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        refreshKnowledge();
        return slot >= 0 && slot < knowledgeCache.size() ? ModCommonConfig.MAXIMUM_EXPOSED_STACK_SIZE.get() : 0;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= getSlots() || !allowedByMachine(stack)
                || !ProjectEEmcAdapter.hasValue(stack)) {
            return false;
        }

        ItemInfo persistent = ProjectEEmcAdapter.getPersistentInfo(single(stack));
        boolean known = provider().hasKnowledge(persistent);
        // Match insertItem's real acceptance rules so AE2/RS do not advertise
        // unknown items as insertable when the Alchemical Algorithms are absent.
        return known || !machine.getInventory().getStackInSlot(1).isEmpty();
    }

    private static ItemStack single(ItemStack stack) {
        ItemStack result = stack.copy();
        result.setCount(1);
        return result;
    }
}