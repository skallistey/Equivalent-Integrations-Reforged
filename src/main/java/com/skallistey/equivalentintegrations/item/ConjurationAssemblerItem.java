package com.skallistey.equivalentintegrations.item;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraftforge.client.IItemRenderProperties;
import java.math.BigInteger;
import javax.annotation.Nullable;
import com.skallistey.equivalentintegrations.emc.ProjectEEmcAdapter;
import com.skallistey.equivalentintegrations.emc.EmcService;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import com.skallistey.equivalentintegrations.menu.ConjurationAssemblerMenu;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.world.level.Level;

/** Owner-bound EMC filter tool. Its filter and colour are stored on the stack. */
public final class ConjurationAssemblerItem extends Item {
    private static final String OWNER_TAG = "OwnerUUID";
    private static final String FILTER_TAG = "Filter";
    private static final String COLOR_TAG = "Color";

    public ConjurationAssemblerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(new TranslatableComponent("tooltip.equivalentintegrations.conjuration_assembler"));
        ItemStack filter = getFilter(stack);
        if (!filter.isEmpty()) {
            tooltip.add(new TranslatableComponent("tooltip.equivalentintegrations.assembler_filter", filter.getHoverName())
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(new IItemRenderProperties() {
            private final net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer renderer =
                    new com.skallistey.equivalentintegrations.client.ConjurationAssemblerRenderer();

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getItemStackRenderer() {
                return renderer;
            }
        });
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCrouching()) return InteractionResultHolder.pass(stack);
        return bindOrOpen(level, player, hand, stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        ItemStack assembler = context.getItemInHand();
        if (player.isCrouching()) {
            return bindOrOpen(context.getLevel(), player, context.getHand(), assembler).getResult();
        }
        UUID owner = getOwner(assembler);
        if (owner == null || !owner.equals(player.getUUID())) return InteractionResult.FAIL;

        ItemStack filter = getFilter(assembler);
        if (filter.isEmpty()) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;

        ItemStack singleFilter = filter.copy();
        singleFilter.setCount(1);
        ItemInfo persistentInfo = ProjectEEmcAdapter.getPersistentInfo(singleFilter);
        IKnowledgeProvider knowledge = ProjectEAPI.getTransmutationProxy().getKnowledgeProviderFor(owner);
        if (!knowledge.hasKnowledge(persistentInfo)) return InteractionResult.FAIL;

        long unitValue = ProjectEEmcAdapter.getValue(singleFilter);
        if (unitValue <= 0) return InteractionResult.FAIL;
        BigInteger unitCost = BigInteger.valueOf(unitValue);
        BigInteger balance = EmcService.getBalance(serverPlayer.getServer(), owner);
        int offeredCount = balance.divide(unitCost).min(BigInteger.valueOf(64)).intValue();
        if (offeredCount <= 0) return InteractionResult.FAIL;
        BigInteger baseOfferCost = unitCost.multiply(BigInteger.valueOf(offeredCount));
        BigInteger reservedCost = baseOfferCost;
        // The upstream virtual inventory chooses the offered count from base EMC,
        // then clamps the efficiency surcharge to the remaining balance. Do not
        // reduce the offered stack merely because the surcharge crosses the balance.
        if (baseOfferCost.compareTo(BigInteger.valueOf(Integer.MAX_VALUE)) >= 0) {
            reservedCost = reservedCost.add(BigInteger.valueOf(offeredCount));
        }
        reservedCost = reservedCost.min(balance);
        if (!EmcService.withdraw(serverPlayer.getServer(), owner, reservedCost)) return InteractionResult.FAIL;

        ItemStack originalHand = player.getItemInHand(context.getHand());
        ItemStack offered = filter.copy();
        offered.setCount(offeredCount);
        InteractionResult blockResult = InteractionResult.PASS;
        int usedCount = 0;
        try {
            player.setItemInHand(context.getHand(), offered);
            BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
                    context.getClickedPos(), context.isInside());
            blockResult = level.getBlockState(context.getClickedPos())
                    .use(level, player, context.getHand(), hit);
            ItemStack afterUse = player.getItemInHand(context.getHand());
            // Match the upstream getDelta rule: item identity/count determine
            // consumption; durability changes on tools must not charge the whole offer.
            int remaining = afterUse.isEmpty() || afterUse.getItem() != filter.getItem()
                    ? 0 : afterUse.getCount();
            usedCount = Math.max(0, Math.min(offeredCount, offeredCount - remaining));
        } catch (RuntimeException exception) {
            blockResult = InteractionResult.FAIL;
            usedCount = 0;
        } finally {
            player.setItemInHand(context.getHand(), originalHand);
            player.getInventory().setChanged();
        }

        BigInteger usedBaseCost = unitCost.multiply(BigInteger.valueOf(usedCount));
        BigInteger usedCost = usedBaseCost;
        if (usedBaseCost.compareTo(BigInteger.valueOf(Integer.MAX_VALUE)) >= 0) {
            usedCost = usedCost.add(BigInteger.valueOf(usedCount));
        }
        usedCost = usedCost.min(balance);
        BigInteger refund = reservedCost.subtract(usedCost).max(BigInteger.ZERO);
        if (refund.signum() > 0) EmcService.deposit(serverPlayer.getServer(), owner, refund);

        if (usedCount > 0) return blockResult.consumesAction()
                ? blockResult : InteractionResult.sidedSuccess(false);
        return blockResult;
    }

    private InteractionResultHolder<ItemStack> bindOrOpen(Level level, Player player,
                                                            InteractionHand hand, ItemStack stack) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) {
            UUID owner = getOwner(stack);
            // Upstream behavior lets the sneaking player rebind the assembler,
            // retaining its filter and colour while changing only its owner.
            if (!player.getUUID().equals(owner)) {
                stack.getOrCreateTag().putUUID(OWNER_TAG, player.getUUID());
                player.getInventory().setChanged();
                owner = player.getUUID();
            }
            if (player instanceof ServerPlayer serverPlayer) {
                int slot = player.getInventory().selected;
                NetworkHooks.openGui(serverPlayer,
                        new SimpleMenuProvider((id, inventory, viewer) ->
                                new ConjurationAssemblerMenu(id, inventory, slot),
                                new TranslatableComponent("container.equivalentintegrations.conjuration_assembler")),
                        buffer -> buffer.writeVarInt(slot));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Nullable
    public static UUID getOwner(ItemStack stack) {
        return stack.hasTag() && stack.getTag().hasUUID(OWNER_TAG)
                ? stack.getTag().getUUID(OWNER_TAG) : null;
    }

    public static boolean isOwnedBy(ItemStack stack, UUID playerId) {
        return playerId.equals(getOwner(stack));
    }

    public static ItemStack getFilter(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains(FILTER_TAG, Tag.TAG_COMPOUND)) return ItemStack.EMPTY;
        return ItemStack.of(stack.getTag().getCompound(FILTER_TAG));
    }

    public static boolean setFilter(ItemStack assembler, ItemStack filter) {
        if (assembler.isEmpty() || filter.isEmpty() || !ProjectEEmcAdapter.hasValue(filter)) return false;
        ItemStack singleFilter = filter.copy();
        singleFilter.setCount(1);
        assembler.getOrCreateTag().put(FILTER_TAG, singleFilter.save(new CompoundTag()));
        assembler.getOrCreateTag().putInt("CustomModelData", getColor(assembler) + 1);
        return true;
    }

    public static void clearFilter(ItemStack stack) {
        if (stack.hasTag()) {
            stack.getTag().remove(FILTER_TAG);
            stack.getTag().putInt("CustomModelData", 0);
        }
    }

    public static int getColor(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains(COLOR_TAG)) return 9;
        return Math.max(0, Math.min(15, stack.getTag().getInt(COLOR_TAG)));
    }

    public static void setColor(ItemStack stack, int color) {
        int safeColor = Math.max(0, Math.min(15, color));
        stack.getOrCreateTag().putInt(COLOR_TAG, safeColor);
        stack.getOrCreateTag().putInt("CustomModelData", getFilter(stack).isEmpty() ? 0 : safeColor + 1);
    }

    public static boolean matchesFilter(ItemStack assembler, ItemStack candidate) {
        ItemStack filter = getFilter(assembler);
        // Upstream filter matching intentionally ignores NBT and durability.
        return !filter.isEmpty() && !candidate.isEmpty() && filter.getItem() == candidate.getItem();
    }
}