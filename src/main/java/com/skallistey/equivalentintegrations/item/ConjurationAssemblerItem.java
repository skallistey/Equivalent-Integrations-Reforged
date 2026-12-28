package com.skallistey.equivalentintegrations.item;

import java.util.UUID;
import javax.annotation.Nullable;
import com.skallistey.equivalentintegrations.emc.ProjectEEmcAdapter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkHooks;
import com.skallistey.equivalentintegrations.menu.ConjurationAssemblerMenu;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCrouching()) return InteractionResultHolder.pass(stack);
        return bindOrOpen(level, player, hand, stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isCrouching()) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        bindOrOpen(context.getLevel(), player, context.getHand(), stack);
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private InteractionResultHolder<ItemStack> bindOrOpen(Level level, Player player,
                                                            InteractionHand hand, ItemStack stack) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) {
            UUID owner = getOwner(stack);
            if (owner == null) {
                stack.getOrCreateTag().putUUID(OWNER_TAG, player.getUUID());
                player.getInventory().setChanged();
                owner = player.getUUID();
            }
            if (!owner.equals(player.getUUID())) {
                player.displayClientMessage(new TranslatableComponent("message.equivalentintegrations.assembler.not_owner"), true);
                return InteractionResultHolder.fail(stack);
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
        if (assembler.isEmpty() || filter.isEmpty() || !ProjectEEmcAdapter.hasValue(filter)
                || filter.hasTag() || filter.isDamaged()) return false;
        ItemStack singleFilter = filter.copy();
        singleFilter.setCount(1);
        assembler.getOrCreateTag().put(FILTER_TAG, singleFilter.save(new CompoundTag()));
        return true;
    }

    public static void clearFilter(ItemStack stack) {
        if (stack.hasTag()) {
            stack.getTag().remove(FILTER_TAG);
            if (stack.getTag().isEmpty()) stack.setTag(null);
        }
    }

    public static int getColor(ItemStack stack) {
        if (!stack.hasTag()) return 0;
        return Math.max(0, Math.min(15, stack.getTag().getInt(COLOR_TAG)));
    }

    public static void setColor(ItemStack stack, int color) {
        int safeColor = Math.max(0, Math.min(15, color));
        stack.getOrCreateTag().putInt(COLOR_TAG, safeColor);
        stack.getOrCreateTag().putInt("CustomModelData", safeColor);
    }

    public static boolean matchesFilter(ItemStack assembler, ItemStack candidate) {
        ItemStack filter = getFilter(assembler);
        return !filter.isEmpty() && !candidate.isEmpty() && ItemStack.isSame(filter, candidate);
    }
}