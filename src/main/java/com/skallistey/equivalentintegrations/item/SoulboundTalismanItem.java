package com.skallistey.equivalentintegrations.item;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class SoulboundTalismanItem extends Item {
    public static final String OWNER_UUID = "OwnerUUID";
    public static final String OWNER_NAME = "OwnerName";

    public SoulboundTalismanItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && !isBound(stack)) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putUUID(OWNER_UUID, player.getUUID());
            tag.putString(OWNER_NAME, player.getGameProfile().getName());
        }
        return InteractionResultHolder.pass(stack);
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