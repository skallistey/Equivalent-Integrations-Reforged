package com.skallistey.equivalentintegrations.item;

import net.minecraft.world.item.Item;

/** Owner-bound filter tool; interaction and pickup conversion are implemented separately. */
public final class ConjurationAssemblerItem extends Item {
    public ConjurationAssemblerItem(Properties properties) {
        super(properties.stacksTo(1));
    }
}