package com.tridevmc.davincisvessels.common.content.block;

import com.tridevmc.davincisvessels.client.gui.ContainerAnchorPoint;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class BlockAnchorPoint extends Block implements EntityBlock {
    public static final BooleanProperty SHIP = BooleanProperty.create("ship");

    public BlockAnchorPoint(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SHIP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHIP);
    }

    @Override
    public TileAnchorPoint newBlockEntity(BlockPos pos, BlockState state) {
        return new TileAnchorPoint(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TileAnchorPoint anchor) anchor.place(stack);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer pilot && player.mayBuild()
                && level.getBlockEntity(pos) instanceof TileAnchorPoint anchor) ContainerAnchorPoint.open(pilot, anchor);
        return InteractionResult.SUCCESS;
    }
}
