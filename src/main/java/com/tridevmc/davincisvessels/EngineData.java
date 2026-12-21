package com.tridevmc.davincisvessels;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

class EngineData extends BaseContainerBlockEntity {
    static final int SLOTS = 4;
    private NonNullList<ItemStack> fuel = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    EngineData(BlockPos pos, BlockState state) {
        super(DavincisVessels.ENGINE_DATA.get(), pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("ship.davincisvessels.engine");
    }

    @Override
    protected EngineMenu createMenu(int id, Inventory inventory) {
        return new EngineMenu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return stack.has(DataComponents.COOKING_FUEL);
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return fuel;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        fuel = items;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ContainerHelper.loadAllItems(input, fuel);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, fuel);
    }
}
