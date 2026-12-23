package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Slots are positioned by the screen, so containers only need to add them in order with the player's inventory last.
 */
abstract class ContainerPlayerInventory extends CompoundContainerMenu {
    ContainerPlayerInventory(int window) {
        super(DavincisVesselsMod.CONTENT.universalContainerType, window);
    }

    protected void bindPlayerInventory(Inventory inventoryPlayer) {
        addStandardInventorySlots(inventoryPlayer, 0, 0);
    }

    /**
     * Called when a player shift-clicks on a slot.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotNum) {
        Slot slot = getSlot(slotNum);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack original = stack.copy();
        int firstPlayerSlot = slots.size() - Inventory.INVENTORY_SIZE;
        boolean moved;
        if (firstPlayerSlot > 0) {
            moved = slotNum < firstPlayerSlot ? moveItemStackTo(stack, firstPlayerSlot, slots.size(), true)
                    : moveItemStackTo(stack, 0, firstPlayerSlot, false);
        } else {
            moved = slotNum < 27 ? moveItemStackTo(stack, 27, 36, false) : moveItemStackTo(stack, 0, 27, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }
}
