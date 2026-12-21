package com.tridevmc.davincisvessels.client;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.TextInput;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.HelmMenu;
import com.tridevmc.davincisvessels.RenameMessage;
import static com.tridevmc.davincisvessels.client.VesselPanel.text;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

final class HelmScreen extends ComposedUIContainer<HelmMenu> {
    HelmScreen(HelmMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    private final Button undo = new Button(false);
    private final Button mount = new Button(false);

    @Override
    public void containerTick() {
        super.containerTick();
        undo.setEnabled(getMenu().canUndo());
        mount.setEnabled(getMenu().status() == HelmMenu.Status.READY);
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
                    report.label(() -> text("status"));
                    report.body().e(new Grid(2, 8, 3), grid -> {
                        var fields = new VesselPanel(grid);
                        fields.label(() -> text("name"));
                        grid.e(name, field -> field.layout().fixedSize(114, 14));
                        row(fields, "result", () -> text(menu.status().name().toLowerCase(Locale.ROOT)));
                        row(fields, "type", this::type);
                        row(fields, "blocks", () -> Component.literal(Integer.toString(menu.blocks())));
                        row(fields, "balloons", () -> text("ratio", menu.balloons(),
                                menu.blocks() == 0 ? 0 : menu.balloons() * 100 / menu.blocks()));
                        row(fields, "tiles", () -> Component.literal(Integer.toString(menu.tiles())));
                        row(fields, "mass", () -> text("weight", menu.mass()));
                    });
                    if (compact) report.row(1, buttons -> actions(buttons, name, true));
                });
                stack.panel(inventory -> inventory.inventorySlots(menu, 0));
            });
        });
    }

    private void actions(VesselPanel buttons, TextInput name, boolean compact) {
        buttons.button(compact ? 88 : 100, new Button(),
                () -> text(name.isEditable() ? "done" : "rename"), () -> rename(name));
        buttons.button(compact ? 80 : 100, "assemble", () -> send(HelmMenu.Action.ASSEMBLE));
        buttons.button(compact ? 37 : 100, undo, () -> text("undo"), () -> send(HelmMenu.Action.UNDO));
        buttons.button(compact ? 68 : 100, mount, () -> text("mount"), () -> send(HelmMenu.Action.MOUNT));
    }

    private void rename(TextInput name) {
        if (name.isEditable()) {
            if (name.getValue().isBlank()) name.setValue(getTitle().getString());
            else new RenameMessage(getMenu().containerId, name.getValue()).sendToServer();
            name.setEditable(false).setBordered(false);
            if (name.isFocused()) name.getNode().getTree().requestFocus(null);
        } else {
            name.setEditable(true).setBordered(true);
            name.getNode().getTree().requestFocus(name.getNode());
        }
    }

    private void row(VesselPanel fields, String key, java.util.function.Supplier<Component> value) {
        fields.label(() -> text(key));
        fields.label(value);
    }

    private Component type() {
        if (getMenu().blocks() == 0) return text("unknown");
        return text(getMenu().balloons() * 5 >= getMenu().blocks() * 2 ? "airship" : "boat");
    }

    private void send(HelmMenu.Action action) {
        VesselPanel.send(getMenu(), action.ordinal());
    }
}
