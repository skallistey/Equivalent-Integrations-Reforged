package com.skallistey.equivalentintegrations.block;

import com.skallistey.equivalentintegrations.registry.ModContent;
import com.skallistey.equivalentintegrations.menu.TransmutationMachineMenu;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.BlockHitResult;

public final class TransmutationMachineBlock extends BaseEntityBlock {
    public enum MachineKind { CHAMBER, DISASSEMBLER }
    public static final BooleanProperty ACTIVE = BlockStateProperties.LIT;
    private final MachineKind kind;

    public TransmutationMachineBlock(MachineKind kind) {
        super(BlockBehaviour.Properties.of(Material.METAL).strength(4.0F, 6.0F)
                .sound(SoundType.METAL).requiresCorrectToolForDrops());
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(ACTIVE, false));
    }

    public MachineKind getKind() { return kind; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransmutationMachineBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof TransmutationMachineBlockEntity machine) {
            for (int slot = 0; slot < machine.getInventory().getSlots(); slot++) {
                ItemStack stack = machine.getInventory().getStackInSlot(slot);
                if (!stack.isEmpty()) Block.popResource(level, pos, stack);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof TransmutationMachineBlockEntity machine) {
            if (!machine.canAccess(player.getUUID())) {
                player.displayClientMessage(new TranslatableComponent("message.equivalentintegrations.machine.not_owner"), true);
                return InteractionResult.CONSUME;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                String title = kind == MachineKind.CHAMBER
                        ? "container.equivalentintegrations.transmutation_chamber"
                        : "container.equivalentintegrations.transmutation_disassembler";
                NetworkHooks.openScreen(serverPlayer,
                        new SimpleMenuProvider((id, inventory, viewer) ->
                                new TransmutationMachineMenu(id, inventory, machine),
                                new TranslatableComponent(title)), pos);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}