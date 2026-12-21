package com.tridevmc.davincisvessels;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;

public final class EngineMenu extends CompoundContainerMenu {
    private final Container engine;

    EngineMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(EngineData.SLOTS));
    }

    EngineMenu(int id, Inventory inventory, Container engine) {
        super(DavincisVessels.ENGINE_MENU.get(), id);
        this.engine = engine;
        for (int i = 0; i < EngineData.SLOTS; i++) {
            addSlot(new Slot(engine, i, 0, 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.has(net.minecraft.core.component.DataComponents.COOKING_FUEL);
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
        boolean moved = index < EngineData.SLOTS ? moveItemStackTo(stack, EngineData.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, EngineData.SLOTS, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
