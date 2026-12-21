package com.tridevmc.davincisvessels;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class Helm extends Block implements EntityBlock {

    Helm(Properties properties) {
        super(properties.strength(2).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING,
                rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    public HelmData newBlockEntity(BlockPos pos, BlockState state) {
        return new HelmData(pos, state);
    }

    static boolean boundary(BlockState state) {
        return state.is(DavincisVessels.BUFFER.get()) || state.is(DavincisVessels.STICKY.get())
                || state.is(Blocks.GRASS_BLOCK) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.BEDROCK) || state.is(BlockTags.BASE_STONE_NETHER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!player.mayBuild() || player.isPassenger()) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer pilot && level.getBlockEntity(pos) instanceof HelmData helm) {
            HelmMenu.open(pilot, helm);
        }
        return InteractionResult.SUCCESS;
    }
}
