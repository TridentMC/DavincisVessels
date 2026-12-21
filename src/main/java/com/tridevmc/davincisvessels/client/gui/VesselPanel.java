package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;
import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Column;
import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.InventorySlot;
import com.tridevmc.compound.ui.element.Label;
import com.tridevmc.compound.ui.element.Panel;
import com.tridevmc.compound.ui.element.Row;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import com.tridevmc.davincisvessels.DavincisVesselsMod;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.Consumer;
import java.util.function.Supplier;

record VesselPanel(ICompositionScope body) {
    static IScreenSprite sprite(String name) {
        return IScreenSprite.of(Identifier.fromNamespaceAndPath(DavincisVesselsMod.MOD_ID, name));
    }

    static void open(ICompositionScope scope, Consumer<VesselPanel> content) {
        scope.e(new Stack(), root -> {
            root.layout().fillMax().contentAlignment(Alignment.CENTER);
            new VesselPanel(root).row(2, content);
        });
    }

    void row(int gap, Consumer<VesselPanel> content) {
        body.e(new Row(), row -> {
            row.layout().spacing(gap);
            content.accept(new VesselPanel(row));
        });
    }

    void column(int gap, Consumer<VesselPanel> content) {
        body.e(new Column(), column -> {
            column.layout().spacing(gap).horizontalAlignment(Alignment.CENTER);
            content.accept(new VesselPanel(column));
        });
    }

    void panel(Consumer<VesselPanel> content) {
        body.e(new Panel(), panel -> panel.fillSlot(Panel.CONTENT_SLOT, slot ->
                slot.e(new Column(), column -> {
                    column.layout().padding(7).spacing(5);
                    content.accept(new VesselPanel(column));
                })));
    }

    static Component text(String key, Object... args) {
        return Component.translatable("ship.davincisvessels." + key, args);
    }

    void label(Supplier<Component> value) {
        body.e(new Label(value, () -> 0xFF404040, () -> false));
    }

    void button(int width, String key, Runnable press) {
        button(width, new Button(), () -> text(key), press);
    }

    void button(int width, Button button, Supplier<Component> value, Runnable press) {
        body.e(button, control -> {
            control.layout().fixedSize(width, 20);
            control.fillSlot(Button.CONTENT_SLOT, slot ->
                    slot.e(new Label(value, () -> button.isEnabled() ? 0xFFFFFFFF : 0xFFA0A0A0)));
            button.addPressListener((mx, my) -> press.run());
        });
    }

    static void send(CompoundContainerMenu menu, int action) {
        Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, action);
    }

    void inventory(CompoundContainerMenu menu, int first) {
        label(() -> Component.translatable("container.inventory"));
        inventorySlots(menu, first);
    }

    void inventorySlots(CompoundContainerMenu menu, int first) {
        slots(menu, first, 27, 9);
        slots(menu, first + 27, 9, 9);
    }

    void slots(CompoundContainerMenu menu, int start, int count, int columns) {
        body.e(new Grid(columns, 0, 0), grid -> {
            for (int i = start; i < start + count; i++) grid.e(new InventorySlot(menu, i));
        });
    }
}
