package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.tileentity.TileEngine;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ContainerEngine extends ContainerPlayerInventory {
    private final Container engine;

    public ContainerEngine(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(TileEngine.SLOTS));
    }

    public ContainerEngine(int id, Inventory inventory, Container engine) {
        super(DavincisVesselsMod.CONTENT.containerEngine.get(), id);
        this.engine = engine;
        for (int i = 0; i < TileEngine.SLOTS; i++) {
            addSlot(new Slot(engine, i, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.has(DataComponents.COOKING_FUEL);
                }
            });
        }
        addStandardInventorySlots(inventory, 0, 0);
    }

    @Override
    public boolean stillValid(Player player) {
        return engine.stillValid(player);
    }
}
