package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.davincisvessels.common.tileentity.TileEngine;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ContainerEngine extends ContainerPlayerInventory {
    public final TileEngine engine;
    public final Player player;

    public ContainerEngine(int window, TileEngine engine, Player player) {
        super(window);
        this.engine = engine;
        this.player = player;

        for (int i = 0; i < engine.getContainerSize(); i++) {
            addSlot(new SlotFuel(engine, i, 0, 0));
        }

        bindPlayerInventory(player.getInventory());
    }

    @Override
    public boolean stillValid(Player player) {
        return engine.stillValid(player);
    }

    public static class SlotFuel extends Slot {
        public SlotFuel(Container inventory, int id, int x, int y) {
            super(inventory, id, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack itemstack) {
            return itemstack.has(DataComponents.COOKING_FUEL);
        }
    }
}
