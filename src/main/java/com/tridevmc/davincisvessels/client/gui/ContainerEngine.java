package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;
import com.tridevmc.davincisvessels.common.tileentity.TileEngine;
import com.tridevmc.davincisvessels.DavincisVesselsMod;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;

public final class ContainerEngine extends CompoundContainerMenu {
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
        for (int i = 9; i < 45; i++) {
            addSlot(new Slot(inventory, i % 36, 0, 0));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return engine.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = getSlot(index);
        var stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var original = stack.copy();
        boolean moved = index < TileEngine.SLOTS ? moveItemStackTo(stack, TileEngine.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, TileEngine.SLOTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
