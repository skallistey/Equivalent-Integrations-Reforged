package com.skallistey.equivalentintegrations.item;

import java.math.BigInteger;
import java.util.List;
import java.util.UUID;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import com.skallistey.equivalentintegrations.EquivalentIntegrationsReforged;
import com.skallistey.equivalentintegrations.emc.EmcService;
import com.skallistey.equivalentintegrations.emc.ProjectEEmcAdapter;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = EquivalentIntegrationsReforged.MOD_ID)
public final class ConjurationAssemblerPickupEvents {
    private ConjurationAssemblerPickupEvents() {}

    @SubscribeEvent
    public static void onItemPickup(EntityItemPickupEvent event) {
        if (event.getPlayer().level.isClientSide) return;
        ItemStack dropped = event.getItem().getItem();
        if (dropped.isEmpty() || dropped.hasTag() || dropped.isDamaged()
                || !ProjectEEmcAdapter.hasValue(dropped)) return;

        Inventory inventory = event.getPlayer().getInventory();
        for (ItemStack assembler : inventory.items) {
            if (capture(event, assembler, dropped)) return;
        }
        for (ItemStack assembler : inventory.offhand) {
            if (capture(event, assembler, dropped)) return;
        }
    }

    private static boolean capture(EntityItemPickupEvent event, ItemStack assembler, ItemStack dropped) {
        if (assembler.isEmpty() || !(assembler.getItem() instanceof ConjurationAssemblerItem)) return false;
        UUID owner = ConjurationAssemblerItem.getOwner(assembler);
        if (owner == null || !owner.equals(event.getPlayer().getUUID())) return false;

        ItemStack filter = ConjurationAssemblerItem.getFilter(assembler);
        // Match upstream isItemEqualIgnoreDurability: filter NBT/damage does not narrow the item type.
        if (filter.isEmpty() || filter.getItem() != dropped.getItem()) return false;

        ItemStack single = dropped.copy();
        single.setCount(1);
        ItemInfo persistent = ProjectEEmcAdapter.getPersistentInfo(single);
        IKnowledgeProvider knowledge = ProjectEAPI.getTransmutationProxy().getKnowledgeProviderFor(owner);
        if (!knowledge.hasKnowledge(persistent)) return false;

        long sellValue = ProjectEEmcAdapter.getSellValue(single);
        if (sellValue <= 0) return false;
        BigInteger gross = BigInteger.valueOf(sellValue).multiply(BigInteger.valueOf(dropped.getCount()));
        BigInteger credit = gross.compareTo(BigInteger.valueOf(Integer.MAX_VALUE)) >= 0
                ? gross.subtract(BigInteger.valueOf(dropped.getCount())).max(BigInteger.ZERO) : gross;
        MinecraftServer server = event.getPlayer().getServer();
        if (server == null) return false;

        EmcService.deposit(server, owner, credit);
        ItemEntity entity = event.getItem();
        entity.setItem(ItemStack.EMPTY);
        entity.discard();
        event.setCanceled(true);
        return true;
    }
}