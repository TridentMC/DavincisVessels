package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

abstract class ContainerPlayerInventory extends CompoundContainerMenu {
    ContainerPlayerInventory(MenuType<?> type, int id, Inventory inventory) {
        super(type, id);
        for (int i = 9; i < 45; i++) addSlot(new Slot(inventory, i % 36, 0, 0));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = getSlot(index);
        var stack = slot.getItem();
        var original = stack.copy();
        if (!(index < 27 ? moveItemStackTo(stack, 27, 36, false)
                : moveItemStackTo(stack, 0, 27, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
