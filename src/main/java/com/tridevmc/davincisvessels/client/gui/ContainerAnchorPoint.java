package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ContainerAnchorPoint extends ContainerPlayerInventory {
    public final TileAnchorPoint anchorPoint;
    public final Player player;

    public ContainerAnchorPoint(int window, TileAnchorPoint anchorPoint, Player player) {
        super(window);
        this.anchorPoint = anchorPoint;
        this.player = player;

        addSlot(new SlotAnchor(this.anchorPoint, 0, 0, 0));
        bindPlayerInventory(player.getInventory());
    }

    @Override
    public boolean stillValid(Player player) {
        return anchorPoint.stillValid(player);
    }

    public static class SlotAnchor extends Slot {
        public SlotAnchor(Container inventoryIn, int index, int xPosition, int yPosition) {
            super(inventoryIn, index, xPosition, yPosition);
        }

        @Override
        public boolean mayPlace(ItemStack itemstack) {
            return TileAnchorPoint.isItemAnchor(itemstack);
        }
    }

}
