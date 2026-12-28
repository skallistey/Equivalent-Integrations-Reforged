package com.skallistey.equivalentintegrations.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModCommonConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue GENERATOR_EMC_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue MAXIMUM_EXPOSED_STACK_SIZE;
    public static final ForgeConfigSpec.BooleanValue EXPOSE_INVALID_TALISMAN;
    public static final ForgeConfigSpec.BooleanValue EXPOSE_DUMMY_TEST_ITEMS;
    public static final ForgeConfigSpec COMMON_SPEC;

    static {
        BUILDER.push("general");
        GENERATOR_EMC_MULTIPLIER = BUILDER
                .comment("Divides generator catalyst efficiency. Lower values increase EMC cost.")
                .defineInRange("generatorEmcMultiplier", 1.0D, 0.01D, 100.0D);
        MAXIMUM_EXPOSED_STACK_SIZE = BUILDER
                .comment("Maximum virtual stack size exposed by transmutation machines.")
                .defineInRange("maximumExposedStackSize", 1_000_000, 64, Integer.MAX_VALUE);
        EXPOSE_INVALID_TALISMAN = BUILDER
                .comment("Whether invalid or unbound talismans are exposed in virtual inventories.")
                .define("exposeInvalidTalisman", false);
        EXPOSE_DUMMY_TEST_ITEMS = BUILDER
                .comment("Whether ProjectE dummy/test items are exposed in virtual inventories.")
                .define("exposeDummyTestItems", false);
        BUILDER.pop();
        COMMON_SPEC = BUILDER.build();
    }

    private ModCommonConfig() {}
}