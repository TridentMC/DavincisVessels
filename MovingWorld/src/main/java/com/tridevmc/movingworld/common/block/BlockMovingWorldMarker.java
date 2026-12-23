package com.tridevmc.movingworld.common.block;

import com.tridevmc.movingworld.common.tile.TileMovingMarkingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

public abstract class BlockMovingWorldMarker extends BaseEntityBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected BlockMovingWorldMarker(Properties properties) {
        super(properties);
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, @Nullable LivingEntity entity, ItemStack itemStack) {
        super.setPlacedBy(world, pos, state, entity, itemStack);

        if (world != null && !world.isClientSide() && entity instanceof Player) {
            if (world.getBlockEntity(pos) != null && world.getBlockEntity(pos) instanceof TileMovingMarkingBlock) {
                TileMovingMarkingBlock tile = (TileMovingMarkingBlock) world.getBlockEntity(pos);
                tile.getInfo().setOwner(((Player) entity).getUUID());
            }
        }
    }
}
