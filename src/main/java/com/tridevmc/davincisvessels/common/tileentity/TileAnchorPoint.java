package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.client.gui.ContainerAnchorPoint;
import com.tridevmc.davincisvessels.common.IElementProvider;
import com.tridevmc.movingworld.api.IMovingTile;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class TileAnchorPoint extends BlockEntity implements IMovingTile, Container, IElementProvider<ContainerAnchorPoint> {

    public ItemStack content;
    public BlockPos chunkPos;
    private AnchorInstance instance;
    private EntityMovingWorld activeVessel;

    public TileAnchorPoint(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileAnchorPoint, pos, state);
        activeVessel = null;
        instance = new AnchorInstance();
        content = ItemStack.EMPTY;
    }

    public static boolean isItemAnchor(ItemStack itemstack) {
        return itemstack.is(DavincisVesselsMod.CONTENT.blockAnchorPoint.asItem());
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        tag.read("INSTANCE", CompoundTag.CODEC).ifPresent(instanceCompound -> {
            instance = new AnchorInstance();
            instance.deserializeNBT(instanceCompound);
        });
        content = tag.read("item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        tag.store("INSTANCE", CompoundTag.CODEC, instance.serializeNBT());
        if (!content.isEmpty()) {
            tag.store("item", ItemStack.CODEC, content);
        }
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld movingWorld, BlockPos chunkPos) {
        this.chunkPos = chunkPos;
        activeVessel = movingWorld;
    }

    @Override
    public EntityMovingWorld getParentMovingWorld() {
        return activeVessel;
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld entityMovingWorld) {
        setParentMovingWorld(entityMovingWorld, BlockPos.ZERO);
    }

    public AnchorInstance getInstance() {
        return instance;
    }

    public void setInstance(AnchorInstance instance) {
        this.instance = instance;
        this.instance.setChanged(true);
    }

    @Override
    public BlockPos getChunkPos() {
        return chunkPos;
    }

    @Override
    public void setChunkPos(BlockPos chunkPos) {
        this.chunkPos = chunkPos;
    }

    @Override
    public void tick(MobileChunk mobileChunk) {
    }

    @Override
    public String toString() {
        return String.format("TileAnchorPoint at %s with state {%s} and INSTANCE {%s}", worldPosition, getBlockState(), instance);
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return content.isEmpty();
    }

    @Override
    public ItemStack getItem(int index) {
        return content;
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        ItemStack splitResult = content.split(count);
        this.setChanged();
        return splitResult;
    }

    /**
     * Removes a stack from the given slot and returns it.
     */
    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack removeResult = content;
        content = ItemStack.EMPTY;
        return removeResult;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        this.content = stack;
        stack.limitSize(this.getMaxStackSize());
        this.setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return isItemAnchor(stack);
    }

    @Override
    public void clearContent() {
        content = ItemStack.EMPTY;
    }

    public void tick() {
        if (instance.hasChanged()) {
            instance.setChanged(false);
            this.setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public ContainerAnchorPoint createMenu(int window, Inventory playerInv, Player player) {
        return new ContainerAnchorPoint(window, this, player);
    }

    public enum AnchorPointAction {
        LINK, SWITCH
    }
}
