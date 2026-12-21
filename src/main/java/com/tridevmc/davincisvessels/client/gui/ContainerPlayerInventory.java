package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

abstract class ContainerPlayerInventory extends CompoundContainerMenu {
    ContainerPlayerInventory(MenuType<?> type, int id) {
        super(type, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var original = stack.copy();
        int firstPlayerSlot = slots.size() - Inventory.INVENTORY_SIZE;
        boolean moved;
        if (firstPlayerSlot > 0) {
            moved = index < firstPlayerSlot ? moveItemStackTo(stack, firstPlayerSlot, slots.size(), true)
                    : moveItemStackTo(stack, 0, firstPlayerSlot, false);
        } else {
            moved = index < 27 ? moveItemStackTo(stack, 27, 36, false) : moveItemStackTo(stack, 0, 27, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
