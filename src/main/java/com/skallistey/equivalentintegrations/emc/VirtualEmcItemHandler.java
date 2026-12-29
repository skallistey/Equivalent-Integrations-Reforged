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
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider.TargetUpdateType;
import moze_intel.projecte.api.capabilities.block_entity.IEmcStorage.EmcAction;
import moze_intel.projecte.api.capabilities.item.IItemEmcHolder;
import moze_intel.projecte.api.event.PlayerAttemptLearnEvent;
import net.minecraftforge.common.MinecraftForge;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.PlayerHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlock;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlockEntity;
import com.skallistey.equivalentintegrations.config.ModCommonConfig;

/**
 * Thin Forge inventory adapter over ProjectE's public knowledge and EMC APIs.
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
        ServerPlayer player = onlineOwner();
        if (player != null) {
            // Do not let a missing/detaching capability escape through ProjectE's
            // proxy, which internally uses orElseThrow for online players.
            return onlineKnowledge(player);
        }
        return ProjectEAPI.getTransmutationProxy().getKnowledgeProviderFor(owner);
    }

    private void refreshKnowledgeIndex() {
        if (!knowledgeIndexDirty) return;
        knowledgeIndexDirty = false;

        List<ItemInfo> refreshed = new ArrayList<>();
        IKnowledgeProvider knowledge = provider();
        if (knowledge == null) {
            knowledgeIndex = refreshed;
            knowledgeIndexDirty = true;
            return;
        }
        for (ItemInfo info : knowledge.getKnowledge()) {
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

    /**
     * Resolve the online player's ProjectE capability without throwing when it
     * is unavailable (for example during capability teardown or an early tick).
     */
    private IKnowledgeProvider onlineKnowledge(ServerPlayer player) {
        return player == null ? null
                : player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY).resolve().orElse(null);
    }

    /**
     * Mirrors ProjectE's available-EMC calculation using its public provider and
     * EMC-holder APIs. This includes EMC stored in Klein Stars in the input slots.
     */
    private BigInteger availableEmc(IKnowledgeProvider knowledge) {
        if (knowledge == null) return BigInteger.ZERO;
        BigInteger available = knowledge.getEmc();
        IItemHandler inputAndLocks = knowledge.getInputAndLocks();
        for (int slot = 0; slot < inputAndLocks.getSlots(); slot++) {
            if (slot == 8) continue; // ProjectE's lock slot is not spendable EMC.
            ItemStack stack = inputAndLocks.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            IItemEmcHolder holder = stack.getCapability(PECapabilities.EMC_HOLDER_ITEM_CAPABILITY)
                    .resolve().orElse(null);
            if (holder != null) {
                available = available.add(BigInteger.valueOf(holder.getStoredEmc(stack)));
            }
        }
        return available;
    }

    /** Adds EMC using the same provider/Klein-Star order as ProjectE's table. */
    private void addEmc(ServerPlayer player, IKnowledgeProvider knowledge, BigInteger value) {
        if (value.signum() <= 0) {
            if (value.signum() < 0) removeEmc(player, knowledge, value.negate());
            return;
        }
        IItemHandler inputAndLocks = knowledge.getInputAndLocks();
        List<Integer> changedSlots = new ArrayList<>();
        for (int slot = 0; slot < inputAndLocks.getSlots() && value.signum() > 0; slot++) {
            if (slot == 8) continue;
            ItemStack stack = inputAndLocks.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            IItemEmcHolder holder = stack.getCapability(PECapabilities.EMC_HOLDER_ITEM_CAPABILITY)
                    .resolve().orElse(null);
            if (holder == null) continue;
            long request = value.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
            long inserted = holder.insertEmc(stack, request, EmcAction.EXECUTE);
            if (inserted > 0) {
                changedSlots.add(slot);
                value = value.subtract(BigInteger.valueOf(inserted));
            }
        }
        if (!changedSlots.isEmpty()) {
            knowledge.syncInputAndLocks(player, changedSlots,
                    value.signum() == 0 ? TargetUpdateType.ALL : TargetUpdateType.NONE);
        }
        if (value.signum() > 0) {
            knowledge.setEmc(knowledge.getEmc().add(value));
            knowledge.syncEmc(player);
            PlayerHelper.updateScore(player, PlayerHelper.SCOREBOARD_EMC, knowledge.getEmc());
        }
    }

    /** Removes EMC from the provider first, then drains Klein Stars as ProjectE does. */
    private void removeEmc(ServerPlayer player, IKnowledgeProvider knowledge, BigInteger value) {
        if (value.signum() <= 0) {
            if (value.signum() < 0) addEmc(player, knowledge, value.negate());
            return;
        }
        BigInteger currentEmc = knowledge.getEmc();
        if (value.compareTo(currentEmc) > 0) {
            BigInteger remaining = value.subtract(currentEmc);
            IItemHandler inputAndLocks = knowledge.getInputAndLocks();
            List<Integer> changedSlots = new ArrayList<>();
            for (int slot = 0; slot < inputAndLocks.getSlots() && remaining.signum() > 0; slot++) {
                if (slot == 8) continue;
                ItemStack stack = inputAndLocks.getStackInSlot(slot);
                if (stack.isEmpty()) continue;
                IItemEmcHolder holder = stack.getCapability(PECapabilities.EMC_HOLDER_ITEM_CAPABILITY)
                        .resolve().orElse(null);
                if (holder == null) continue;
                long request = remaining.min(BigInteger.valueOf(Long.MAX_VALUE)).longValue();
                long extracted = holder.extractEmc(stack, request, EmcAction.EXECUTE);
                if (extracted > 0) {
                    changedSlots.add(slot);
                    remaining = remaining.subtract(BigInteger.valueOf(extracted));
                }
            }
            if (remaining.signum() == 0) {
                if (!changedSlots.isEmpty()) {
                    knowledge.syncInputAndLocks(player, changedSlots, TargetUpdateType.IF_NEEDED);
                }
                if (currentEmc.signum() > 0) {
                    knowledge.setEmc(BigInteger.ZERO);
                    knowledge.syncEmc(player);
                    PlayerHelper.updateScore(player, PlayerHelper.SCOREBOARD_EMC, BigInteger.ZERO);
                }
                return;
            }
            if (!changedSlots.isEmpty()) {
                knowledge.syncInputAndLocks(player, changedSlots, TargetUpdateType.NONE);
            }
        }
        BigInteger newEmc = currentEmc.subtract(value);
        if (newEmc.signum() < 0) newEmc = BigInteger.ZERO;
        knowledge.setEmc(newEmc);
        knowledge.syncEmc(player);
        PlayerHelper.updateScore(player, PlayerHelper.SCOREBOARD_EMC, newEmc);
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

        IKnowledgeProvider knowledge = onlineKnowledge(player);
        if (knowledge == null) return ItemStack.EMPTY;
        BigInteger available = availableEmc(knowledge);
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
        IKnowledgeProvider knowledge = onlineKnowledge(player);
        if (knowledge == null) return stack;
        boolean known = knowledge.hasKnowledge(persistent);
        boolean canLearn = !machine.getInventory().getStackInSlot(1).isEmpty();
        if (!known && !canLearn) return stack;

        long sellValue = EMCHelper.getEmcSellValue(stack);
        BigInteger credit = BigInteger.valueOf(sellValue).multiply(BigInteger.valueOf(stack.getCount()));

        if (simulate) {
            // The Transmutation Table's consume slot accepts EMC-valued items
            // even when a learn event is cancelled; the event only controls
            // knowledge acquisition, not whether the item can be burned.
            return ItemStack.EMPTY;
        }

        // Match ProjectE's learn event and provider synchronization without
        // constructing its GUI inventory (which assumes the capability is present).
        if (!known && !MinecraftForge.EVENT_BUS.post(
                new PlayerAttemptLearnEvent(player, ItemInfo.fromStack(single), persistent))) {
            if (knowledge.addKnowledge(persistent)) {
                knowledge.syncKnowledgeChange(player, persistent, true);
            }
        }
        addEmc(player, knowledge, credit);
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

        IKnowledgeProvider knowledge = onlineKnowledge(player);
        if (knowledge == null) return ItemStack.EMPTY;
        BigInteger available = availableEmc(knowledge);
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
            removeEmc(player, knowledge, totalCost);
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
        IKnowledgeProvider knowledge = provider();
        return knowledge != null && (knowledge.hasKnowledge(ProjectEEmcAdapter.getPersistentInfo(single(stack)))
                || !machine.getInventory().getStackInSlot(1).isEmpty());
    }

    private static ItemStack single(ItemStack stack) {
        ItemStack result = stack.copy();
        result.setCount(1);
        return result;
    }
}
