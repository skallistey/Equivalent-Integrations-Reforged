package com.skallistey.equivalentintegrations.emc;

import java.util.Objects;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.proxy.IEMCProxy;
import net.minecraft.world.item.ItemStack;

/**
 * Narrow adapter around ProjectE's item EMC registry.
 *
 * <p>Keeping valuation calls here prevents machines and items from depending
 * directly on ProjectE implementation classes.</p>
 */
public final class ProjectEEmcAdapter {
    private ProjectEEmcAdapter() {
    }

    public static boolean hasValue(ItemStack stack) {
        return !Objects.requireNonNull(stack, "stack").isEmpty() && proxy().hasValue(stack);
    }

    /**
     * Returns the total EMC value of this exact stack, including ProjectE bonuses.
     */
    public static long getValue(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0L : proxy().getValue(stack);
    }

    /**
     * Returns the EMC sell value used when items are converted into EMC.
     */
    public static long getSellValue(ItemStack stack) {
        return stack == null || stack.isEmpty() ? 0L : proxy().getSellValue(stack);
    }

    /**
     * Returns ProjectE's normalized persistent item identity for NBT-sensitive knowledge.
     */
    public static ItemInfo getPersistentInfo(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            throw new IllegalArgumentException("Cannot normalize an empty item stack");
        }
        IEMCProxy emcProxy = proxy();
        return emcProxy.getPersistentInfo(ItemInfo.fromStack(stack));
    }

    private static IEMCProxy proxy() {
        IEMCProxy proxy = ProjectEAPI.getEMCProxy();
        if (proxy == null) {
            throw new IllegalStateException("ProjectE EMC API is unavailable");
        }
        return proxy;
    }
}
