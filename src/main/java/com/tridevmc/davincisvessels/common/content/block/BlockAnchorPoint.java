package com.tridevmc.davincisvessels.common.content.block;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.DavincisUIHooks;
import com.tridevmc.davincisvessels.common.tileentity.AnchorInstance;
import com.tridevmc.davincisvessels.common.tileentity.BlockLocation;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;

public class BlockAnchorPoint extends BaseEntityBlock {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final VoxelShape X_SHAPE = Shapes.box(0.375, 0, 0, 0.625, 1, 1);
    private static final VoxelShape Z_SHAPE = Shapes.box(0, 0, 0.375, 1, 1, 0.625);

    public BlockAnchorPoint(Properties properties) {
        super(properties.sound(SoundType.METAL).strength(1F).noOcclusion());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    public void setPlacedBy(Level worldIn, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (worldIn.isClientSide() || !(worldIn.getBlockEntity(pos) instanceof TileAnchorPoint anchorPoint) || !AnchorInstance.isOnItem(stack)) {
            return;
        }

        AnchorInstance instance = AnchorInstance.fromItem(stack);
        instance.setIdentifier(UUID.randomUUID());
        anchorPoint.setInstance(instance);

        for (Map.Entry<UUID, BlockLocation> relation : new ArrayList<>(instance.getRelatedAnchors().entrySet())) {
            Level relationWorld = worldIn.getServer().getLevel(relation.getValue().getDim());
            if (relationWorld != null && relationWorld.getBlockEntity(relation.getValue().getPos()) instanceof TileAnchorPoint relationAnchor
                    && relationAnchor.getInstance().getType() != instance.getType()
                    && relationAnchor.getInstance().getIdentifier().equals(relation.getKey())) {
                relationAnchor.getInstance().addRelation(instance.getIdentifier(), new BlockLocation(pos, worldIn.dimension()));
                relationAnchor.setChanged();
                continue;
            }
            instance.removeRelation(relation.getKey());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level worldIn, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            if (worldIn.getBlockEntity(pos) instanceof TileAnchorPoint anchor && player instanceof ServerPlayer) {
                DavincisUIHooks.openGui((ServerPlayer) player, anchor, pos);
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TileAnchorPoint(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, DavincisVesselsMod.CONTENT.tileAnchorPoint, (w, p, s, tile) -> tile.tick());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }
}
