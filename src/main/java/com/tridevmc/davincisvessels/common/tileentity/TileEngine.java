package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.client.gui.ContainerEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

import java.util.Objects;

public final class TileEngine extends BaseContainerBlockEntity {
    public static final int SLOTS = 4;
    private NonNullList<ItemStack> fuel = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public TileEngine(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileEngine.get(), pos, state);
    }

    public int burn(ServerLevel level) {
        for (int slot = 0; slot < SLOTS; slot++) {
            var fuel = getItem(slot);
            if (fuel.isEmpty()) continue;
            int duration = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL,
                    CookingFuel::burnTime, getLootContext(level, fuel), 0);
            if (duration <= 0) continue;
            var remainder = fuel.getCraftingRemainder();
            if (Objects.nonNull(remainder) && fuel.getCount() > 1) continue;
            fuel.shrink(1);
            if (Objects.nonNull(remainder)) this.fuel.set(slot, remainder.create());
            return duration;
        }
        return 0;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("gui.davincisvessels.engine.title");
    }

    @Override
    protected ContainerEngine createMenu(int id, Inventory inventory) {
        return new ContainerEngine(id, inventory, this);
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
