package com.skallistey.equivalentintegrations.registry;

import com.skallistey.equivalentintegrations.EquivalentIntegrationsReforged;
import com.skallistey.equivalentintegrations.block.TransmutationGeneratorBlock;
import com.skallistey.equivalentintegrations.block.TransmutationGeneratorBlockEntity;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlock;
import com.skallistey.equivalentintegrations.block.TransmutationMachineBlockEntity;
import com.skallistey.equivalentintegrations.item.AlchemicalAlgorithmsItem;
import com.skallistey.equivalentintegrations.item.ConjurationAssemblerItem;
import com.skallistey.equivalentintegrations.item.EfficiencyCatalystItem;
import com.skallistey.equivalentintegrations.item.SoulboundTalismanItem;
import com.skallistey.equivalentintegrations.menu.TransmutationMachineMenu;
import com.skallistey.equivalentintegrations.menu.TransmutationGeneratorMenu;
import com.skallistey.equivalentintegrations.menu.ConjurationAssemblerMenu;
import net.minecraft.world.item.BlockItem;
import com.skallistey.equivalentintegrations.item.DescriptiveBlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModContent {
    public static final CreativeModeTab CREATIVE_TAB = new CreativeModeTab("equivalentintegrations") {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(TRANSMUTATION_CHAMBER_ITEM.get());
        }
    };

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, EquivalentIntegrationsReforged.MOD_ID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, EquivalentIntegrationsReforged.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITIES, EquivalentIntegrationsReforged.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.CONTAINERS, EquivalentIntegrationsReforged.MOD_ID);

    public static final RegistryObject<Block> TRANSMUTATION_CHAMBER = BLOCKS.register(
            "transmutation_chamber",
            () -> new TransmutationMachineBlock(TransmutationMachineBlock.MachineKind.CHAMBER));
    public static final RegistryObject<Block> TRANSMUTATION_DISASSEMBLER = BLOCKS.register(
            "transmutation_disassembler",
            () -> new TransmutationMachineBlock(TransmutationMachineBlock.MachineKind.DISASSEMBLER));
    public static final RegistryObject<Block> TRANSMUTATION_GENERATOR = BLOCKS.register(
            "transmutation_generator", TransmutationGeneratorBlock::new);

    public static final RegistryObject<Item> SOULBOUND_TALISMAN = ITEMS.register(
            "soulbound_talisman", () -> new SoulboundTalismanItem(new Item.Properties().tab(CREATIVE_TAB)));
    public static final RegistryObject<Item> ALCHEMICAL_ALGORITHMS = ITEMS.register(
            "alchemical_algorithms", () -> new AlchemicalAlgorithmsItem(new Item.Properties().tab(CREATIVE_TAB)));
    public static final RegistryObject<Item> EFFICIENCY_CATALYST = ITEMS.register(
            "efficiency_catalyst", () -> new EfficiencyCatalystItem(new Item.Properties().tab(CREATIVE_TAB)));
    public static final RegistryObject<Item> CONJURATION_ASSEMBLER = ITEMS.register(
            "conjuration_assembler", () -> new ConjurationAssemblerItem(new Item.Properties().tab(CREATIVE_TAB)));

    public static final RegistryObject<Item> TRANSMUTATION_CHAMBER_ITEM = ITEMS.register(
            "transmutation_chamber", () -> new DescriptiveBlockItem(TRANSMUTATION_CHAMBER.get(), new Item.Properties().tab(CREATIVE_TAB), "tooltip.equivalentintegrations.transmutation_chamber"));
    public static final RegistryObject<Item> TRANSMUTATION_DISASSEMBLER_ITEM = ITEMS.register(
            "transmutation_disassembler", () -> new DescriptiveBlockItem(TRANSMUTATION_DISASSEMBLER.get(), new Item.Properties().tab(CREATIVE_TAB), "tooltip.equivalentintegrations.transmutation_disassembler"));
    public static final RegistryObject<Item> TRANSMUTATION_GENERATOR_ITEM = ITEMS.register(
            "transmutation_generator", () -> new DescriptiveBlockItem(TRANSMUTATION_GENERATOR.get(), new Item.Properties().tab(CREATIVE_TAB), "tooltip.equivalentintegrations.transmutation_generator"));

    public static final RegistryObject<MenuType<TransmutationMachineMenu>> TRANSMUTATION_MACHINE_MENU =
            MENUS.register("transmutation_machine", () -> IForgeMenuType.create(TransmutationMachineMenu::new));
    public static final RegistryObject<MenuType<TransmutationGeneratorMenu>> TRANSMUTATION_GENERATOR_MENU =
            MENUS.register("transmutation_generator", () -> IForgeMenuType.create(TransmutationGeneratorMenu::new));
    public static final RegistryObject<MenuType<ConjurationAssemblerMenu>> CONJURATION_ASSEMBLER_MENU =
            MENUS.register("conjuration_assembler", () -> IForgeMenuType.create(ConjurationAssemblerMenu::new));

    public static final RegistryObject<BlockEntityType<TransmutationMachineBlockEntity>> TRANSMUTATION_MACHINE =
            BLOCK_ENTITIES.register("transmutation_machine",
                    () -> BlockEntityType.Builder.of(TransmutationMachineBlockEntity::new,
                            TRANSMUTATION_CHAMBER.get(), TRANSMUTATION_DISASSEMBLER.get()).build(null));

    public static final RegistryObject<BlockEntityType<TransmutationGeneratorBlockEntity>> TRANSMUTATION_GENERATOR_ENTITY =
            BLOCK_ENTITIES.register("transmutation_generator",
                    () -> BlockEntityType.Builder.of(TransmutationGeneratorBlockEntity::new,
                            TRANSMUTATION_GENERATOR.get()).build(null));

    private ModContent() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
    }
}
