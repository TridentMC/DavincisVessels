package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.TextInput;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.common.network.HelmClientAction;
import com.tridevmc.davincisvessels.common.network.message.RenameVesselMessage;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import static com.tridevmc.davincisvessels.client.gui.VesselPanel.text;

public final class GuiHelm extends ComposedUIContainer<ContainerHelm> {
    public GuiHelm(ContainerHelm menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private final Button undo = new Button(false);
    private final Button mount = new Button(false);

    @Override
    public void containerTick() {
        super.containerTick();
        undo.setEnabled(getMenu().canUndo());
        mount.setEnabled(Objects.equals(getMenu().status(), ContainerHelm.Status.READY));
    }

    @Override
    protected void compose(ICompositionScope scope) {
        var menu = getMenu();
        boolean compact = width < 360;
        var name = new TextInput(getTitle().getString()).setMaxLength(32)
                .setTextShadow(false).setTextColor(0xFF202020).setTextColorUneditable(0xFF404040)
                .setBordered(false).setEditable(false);
        name.setOnCommit(value -> {
            if (name.isEditable() && name.isFocused()) rename(name);
        });
        VesselPanel.open(scope, frame -> {
            if (!compact) frame.column(1, buttons -> actions(buttons, name, false));
            frame.column(0, stack -> {
                stack.panel(report -> {
                    report.label(() -> text("vesselstatus.title"));
                    report.body().e(new Grid(2, 8, 3), grid -> {
                        var fields = new VesselPanel(grid);
                        fields.label(() -> text("vesselstatus.name"));
                        grid.e(name, field -> field.layout().fixedSize(114, 14));
                        row(fields, "vesselstatus.compilerresult",
                                () -> text("vesselstatus.result." + menu.status().name().toLowerCase(Locale.ROOT)));
                        row(fields, "vesselstatus.vesseltype", this::type);
                        row(fields, "vesselstatus.count.block", () -> Component.literal(Integer.toString(menu.blocks())));
                        row(fields, "vesselstatus.count.balloon", () -> text("vesselstatus.ratio", menu.balloons(),
                                menu.blocks() == 0 ? 0 : menu.balloons() * 100 / menu.blocks()));
                        row(fields, "vesselstatus.count.tileentity", () -> Component.literal(Integer.toString(menu.tiles())));
                        row(fields, "vesselstatus.mass", () -> text("vesselstatus.weight", menu.mass()));
                    });
                    if (compact) report.row(1, buttons -> actions(buttons, name, true));
                });
                stack.panel(inventory -> inventory.inventorySlots(menu, 0));
            });
        });
    }

    private void actions(VesselPanel buttons, TextInput name, boolean compact) {
        buttons.button(compact ? 88 : 100, new Button(),
                () -> text(name.isEditable() ? "vesselstatus.done" : "vesselstatus.rename"), () -> rename(name));
        buttons.button(compact ? 80 : 100, "vesselstatus.compile", () -> send(HelmClientAction.ASSEMBLE));
        buttons.button(compact ? 37 : 100, undo, () -> text("vesselstatus.undo"), () -> send(HelmClientAction.UNDOCOMPILE));
        buttons.button(compact ? 68 : 100, mount, () -> text("vesselstatus.mount"), () -> send(HelmClientAction.MOUNT));
    }

    private void rename(TextInput name) {
        if (name.isEditable()) {
            if (name.getValue().isBlank()) name.setValue(getTitle().getString());
            else new RenameVesselMessage(getMenu().containerId, name.getValue()).sendToServer();
            name.setEditable(false).setBordered(false);
            if (name.isFocused()) name.getNode().getTree().requestFocus(null);
        } else {
            name.setEditable(true).setBordered(true);
            name.getNode().getTree().requestFocus(name.getNode());
        }
    }

    private void row(VesselPanel fields, String key, Supplier<Component> value) {
        fields.label(() -> text(key));
        fields.label(value);
    }

    private Component type() {
        if (getMenu().blocks() == 0) return text("vesselstatus.type.unknown");
        return text(getMenu().balloons() * 5 >= getMenu().blocks() * 2 ? "vesselstatus.type.airvessel" : "vesselstatus.type.boat");
    }

    private void send(HelmClientAction action) {
        VesselPanel.send(getMenu(), action.ordinal());
    }
}
