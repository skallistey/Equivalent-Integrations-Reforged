package com.skallistey.equivalentintegrations.command;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import com.skallistey.equivalentintegrations.EquivalentIntegrationsReforged;
import com.skallistey.equivalentintegrations.config.ModCommonConfig;
import com.skallistey.equivalentintegrations.emc.EmcService;
import com.skallistey.equivalentintegrations.emc.ProjectEEmcAdapter;
import com.skallistey.equivalentintegrations.emc.VirtualEmcItemHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Commands retained from the original Equivalent Integrations release.
 *
 * <p>Both commands are intentionally player-only, matching the original behavior.</p>
 */
@Mod.EventBusSubscriber(modid = EquivalentIntegrationsReforged.MOD_ID)
public final class ModCommands {
    private static final Logger LOGGER = LogManager.getLogger(EquivalentIntegrationsReforged.MOD_ID);

    private ModCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cleanknowledge")
                .executes(context -> cleanKnowledge(context.getSource())));
        event.getDispatcher().register(Commands.literal("dumpeicache")
                .executes(context -> dumpCache(context.getSource())));
    }

    private static int cleanKnowledge(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }

        IKnowledgeProvider knowledge = ProjectEAPI.getTransmutationProxy()
                .getKnowledgeProviderFor(player.getUUID());
        List<ItemInfo> previous = new ArrayList<>(knowledge.getKnowledge());

        // ProjectE 1.18 stores normalized ItemInfo identities. Rebuild knowledge
        // from repaired stacks so obsolete damage/NBT variants collapse to the
        // same persistent identity instead of remaining as duplicate entries.
        knowledge.clearKnowledge();
        int restored = 0;
        for (ItemInfo info : previous) {
            ItemStack stack = info.createStack();
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.isDamageableItem() && stack.isDamaged()) {
                stack.setDamageValue(0);
            }
            ItemInfo persistent = ProjectEEmcAdapter.getPersistentInfo(stack);
            if (knowledge.addKnowledge(persistent)) {
                restored++;
            }
        }

        knowledge.sync(player);
        VirtualEmcItemHandler.invalidateOwner(player.getUUID());
        source.sendSuccess(new TextComponent("Equivalent Integrations: knowledge cleaned (" + restored + " entries)."), false);
        return restored;
    }

    private static int dumpCache(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }

        IKnowledgeProvider knowledge = ProjectEAPI.getTransmutationProxy()
                .getKnowledgeProviderFor(player.getUUID());
        BigInteger balance = EmcService.getBalance(player.getServer(), player.getUUID());
        int maximum = ModCommonConfig.MAXIMUM_EXPOSED_STACK_SIZE.get();
        List<ItemStack> cached = new ArrayList<>();

        for (ItemInfo info : knowledge.getKnowledge()) {
            ItemStack stack = info.createStack();
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack single = stack.copy();
            single.setCount(1);
            long value = ProjectEEmcAdapter.getValue(single);
            if (value <= 0) {
                continue;
            }
            int count = balance.divide(BigInteger.valueOf(value))
                    .min(BigInteger.valueOf(maximum)).intValue();
            if (count <= 0) {
                continue;
            }
            stack.setCount(count);
            cached.add(stack);
        }

        cached.sort(Comparator.comparing(stack -> stack.getHoverName().getString(),
                String.CASE_INSENSITIVE_ORDER));
        LOGGER.info("Starting dump of cached inventory for {} ({} entries):", player.getGameProfile().getName(), cached.size());
        for (ItemStack stack : cached) {
            LOGGER.info("{} x {}", stack.getHoverName().getString(), stack.getCount());
        }
        LOGGER.info("Dump finished");
        source.sendSuccess(new TextComponent("Equivalent Integrations: dumped " + cached.size()
                + " cached entries to the server log."), false);
        return cached.size();
    }
}
