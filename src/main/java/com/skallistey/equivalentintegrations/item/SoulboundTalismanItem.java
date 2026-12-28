package com.skallistey.equivalentintegrations.item;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.Level;
import java.util.List;

public final class SoulboundTalismanItem extends Item {
    public static final String OWNER_UUID = "OwnerUUID";
    public static final String OWNER_NAME = "OwnerName";

    public SoulboundTalismanItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (!isBound(stack)) {
                CompoundTag tag = stack.getOrCreateTag();
                tag.putUUID(OWNER_UUID, player.getUUID());
                tag.putString(OWNER_NAME, player.getGameProfile().getName());
            }
            player.sendMessage(new TranslatableComponent(
                    "message.equivalentintegrations.talisman.bound", getOwnerName(stack))
                    .withStyle(ChatFormatting.LIGHT_PURPLE), new UUID(0L, 0L));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isBound(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @javax.annotation.Nullable Level level,
                                List<net.minecraft.network.chat.Component> tooltip, TooltipFlag flag) {
        tooltip.add(new TranslatableComponent("tooltip.equivalentintegrations.soulbound_talisman")
                .withStyle(ChatFormatting.GRAY));
        if (isBound(stack)) {
            tooltip.add(new TranslatableComponent("tooltip.equivalentintegrations.talisman_owner", getOwnerName(stack))
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    public static boolean isBound(ItemStack stack) {
        return !stack.isEmpty() && stack.hasTag() && stack.getTag().hasUUID(OWNER_UUID);
    }

    public static UUID getOwner(ItemStack stack) {
        return isBound(stack) ? stack.getTag().getUUID(OWNER_UUID) : null;
    }

    public static String getOwnerName(ItemStack stack) {
        return isBound(stack) ? stack.getTag().getString(OWNER_NAME) : "";
    }
}