package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.client.gui.ContainerEngine;
import com.tridevmc.davincisvessels.common.IElementProvider;
import com.tridevmc.davincisvessels.common.LanguageEntries;
import com.tridevmc.davincisvessels.common.api.tileentity.ITileEngineModifier;
import com.tridevmc.davincisvessels.common.entity.VesselCapabilities;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

public class TileEngine extends BaseContainerBlockEntity implements ITileEngineModifier, IElementProvider<ContainerEngine> {
    public float enginePower;
    public int engineFuelConsumption;
    private NonNullList<ItemStack> itemStacks;
    private int burnTime;
    private boolean running;
    private BlockPos chunkPos;

    public TileEngine(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileEngine, pos, state);
        itemStacks = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        burnTime = 0;
        running = false;
    }

    public TileEngine(BlockPos pos, BlockState state, float power, int fuelconsumption) {
        this(pos, state);

        enginePower = power;
        engineFuelConsumption = fuelconsumption;
    }

    @Override
    protected void loadAdditional(ValueInput tag) {
        super.loadAdditional(tag);
        burnTime = tag.getIntOr("burn", 0);
        engineFuelConsumption = tag.getIntOr("fuelConsumption", DavincisVesselsMod.CONFIG.engineConsumptionRate);
        enginePower = tag.getFloatOr("power", 0);
        running = tag.getBooleanOr("running", false);
        itemStacks = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, itemStacks);
    }

    @Override
    protected void saveAdditional(ValueOutput tag) {
        super.saveAdditional(tag);
        tag.putInt("burn", burnTime);
        tag.putInt("fuelConsumption", engineFuelConsumption);
        tag.putFloat("power", enginePower);
        tag.putBoolean("running", running);
        ContainerHelper.saveAllItems(tag, itemStacks);
    }

    @Override
    public void setChanged() {
        // Engines burn fuel constantly while they're aboard, clients are only told when they start or stop.
        if (chunkPos == null) {
            super.setChanged();
        }
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(LanguageEntries.GUI_ENGINE_TITLE);
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return itemStacks;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        itemStacks = items;
    }

    public boolean isRunning() {
        return running;
    }

    public int getBurnTime() {
        return burnTime;
    }

    public boolean consumeFuel(ServerLevel world, int f) {
        if (burnTime >= f) {
            burnTime -= f;
            return true;
        }

        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack is = itemStacks.get(i);
            int fuel = is.isEmpty() ? 0 : ResolvableInt.getFromItem(is, DataComponents.COOKING_FUEL,
                    CookingFuel::burnTime, getLootContext(world, is), 0);
            ItemStackTemplate remainder = is.getCraftingRemainder();
            if (fuel > 0 && (remainder == null || is.getCount() == 1)) {
                is.shrink(1);
                if (remainder != null) {
                    itemStacks.set(i, remainder.create());
                }
                burnTime += fuel;
                return consumeFuel(world, f);
            }
        }
        return false;
    }

    @Override
    public int getContainerSize() {
        return 4;
    }

    @Override
    public boolean canPlaceItem(int i, ItemStack is) {
        return is.has(DataComponents.COOKING_FUEL);
    }

    @Override
    public float getPowerIncrement(VesselCapabilities vesselCapabilities) {
        return isRunning() ? enginePower : 0;
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld movingWorld, BlockPos chunkPos) {
        // We don't bother with our parent.

        this.chunkPos = chunkPos;
    }

    @Override
    public EntityMovingWorld getParentMovingWorld() {
        return null;
    }

    @Override
    public void setParentMovingWorld(EntityMovingWorld entityMovingWorld) {
        // We don't bother with our parent.
    }

    @Override
    public BlockPos getChunkPos() {
        return chunkPos;
    }

    @Override
    public void setChunkPos(BlockPos chunkPos) {

    }

    @Override
    public void tick(MobileChunk mobileChunk) {
        if (mobileChunk.world instanceof ServerLevel world) {
            boolean wasRunning = running;
            running = consumeFuel(world, engineFuelConsumption);
            if (running != wasRunning) {
                mobileChunk.markTileDirty(chunkPos);
            }
        }
    }

    @Override
    protected ContainerEngine createMenu(int window, Inventory playerInventory) {
        return new ContainerEngine(window, this, playerInventory.player);
    }
}
