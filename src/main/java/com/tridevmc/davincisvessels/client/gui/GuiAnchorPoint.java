package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.ItemDisplay;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.DavincisVesselsMod;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import static com.tridevmc.davincisvessels.client.gui.VesselPanel.text;

public final class GuiAnchorPoint extends ComposedUIContainer<ContainerAnchorPoint> {
    public GuiAnchorPoint(ContainerAnchorPoint menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private final Button previous = new Button(false);
    private final Button next = new Button(false);
    private final Button link = new Button(false);

    @Override
    public void containerTick() {
        super.containerTick();
        previous.setEnabled(getMenu().count() > 1);
        next.setEnabled(getMenu().count() > 1);
        link.setEnabled(getMenu().getSlot(0).hasItem());
    }

    @Override
    protected void compose(ICompositionScope scope) {
        VesselPanel.open(scope, frame -> frame.column(0, stack -> {
            stack.panel(ui -> {
                ui.row(8, row -> {
                    row.body().e(new ItemDisplay(new ItemStack(DavincisVesselsMod.CONTENT.blockAnchorPoint.get())),
                            icon -> icon.layout().fixedSize(40, 40));
                    row.column(4, details -> {
                        details.label(() -> text("position", getTitle()));
                        details.label(() -> text(getMenu().ship() ? "ship" : "land"));
                        arrow(details, next, "up", ContainerAnchorPoint.Action.NEXT);
                        details.label(() -> getMenu().count() == 0 ? text("noneLinked")
                                : text("related", getMenu().relation().toShortString()));
                        arrow(details, previous, "down", ContainerAnchorPoint.Action.PREVIOUS);
                    });
                });
                ui.row(5, actions -> {
                    actions.slots(getMenu(), 0, 1, 1);
                    actions.button(90, link, () -> text("link"), () -> send(ContainerAnchorPoint.Action.LINK));
                    actions.button(90, "switch", () -> send(ContainerAnchorPoint.Action.SWITCH));
                });
            });
            stack.panel(inventory -> inventory.inventorySlots(getMenu(), 1));
        }));
    }

    private void arrow(VesselPanel ui, Button button, String sprite, ContainerAnchorPoint.Action action) {
        button.setSprites(VesselPanel.sprite(sprite), VesselPanel.sprite(sprite + "_hover"),
                VesselPanel.sprite(sprite + "_disabled"));
        button.addPressListener((mx, my) -> send(action));
        ui.body().e(button, arrow -> arrow.layout().fixedSize(175, 12));
    }

    private void send(ContainerAnchorPoint.Action action) {
        VesselPanel.send(getMenu(), action.ordinal());
    }
}
