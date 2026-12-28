package com.skallistey.equivalentintegrations.block;

import com.skallistey.equivalentintegrations.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.BlockHitResult;

public final class TransmutationGeneratorBlock extends BaseEntityBlock {
    public TransmutationGeneratorBlock() {
        super(BlockBehaviour.Properties.of(Material.METAL).strength(4.0F, 6.0F)
                .sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransmutationGeneratorBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                ModContent.TRANSMUTATION_GENERATOR_ENTITY.get(),
                TransmutationGeneratorBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof TransmutationGeneratorBlockEntity generator) {
            if (!generator.canAccess(player.getUUID())) {
                player.displayClientMessage(new TranslatableComponent("message.equivalentintegrations.machine.not_owner"), true);
                return InteractionResult.CONSUME;
            }
            player.displayClientMessage(new TranslatableComponent("message.equivalentintegrations.machine.gui_not_ready"), true);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}