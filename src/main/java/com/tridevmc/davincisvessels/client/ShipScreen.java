package com.tridevmc.davincisvessels.client;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Tooltip;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.HelmMessage;
import com.tridevmc.davincisvessels.ShipMenu;
import com.tridevmc.davincisvessels.Vessel;
import static com.tridevmc.davincisvessels.client.VesselPanel.text;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class ShipScreen extends ComposedUIContainer<ShipMenu> {
    private final Button disassemble = new Button(false);

    ShipScreen(ShipMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        disassemble.setEnabled(getMenu().canDisassemble());
    }

    @Override
    protected void compose(ICompositionScope scope) {
        if (!(Minecraft.getInstance().player.getVehicle() instanceof Vessel ship)) return;
        VesselPanel.open(scope, frame -> {
            frame.panel(ui -> {
                var font = Minecraft.getInstance().font;
                var title = getTitle().getString();
                ui.label(() -> font.width(title) <= 160 ? getTitle()
                        : Component.literal(font.plainSubstrByWidth(title, 150) + "..."));
                ui.button(100, disassemble, () -> text("disassemble"), () -> send(ship, HelmMessage.Action.DOCK));
                ui.button(100, "align", () -> send(ship, HelmMessage.Action.ALIGN));
                ui.inventory(getMenu(), 0);
            });
            if (ship.canSubmerge()) submersion(frame, ship);
        });
    }

    private void submersion(VesselPanel ui, Vessel ship) {
        var toggle = new Button();
        var up = VesselPanel.sprite("surfaced");
        var down = VesselPanel.sprite("submerged");
        var upHover = VesselPanel.sprite("surfaced_hover");
        var downHover = VesselPanel.sprite("submerged_hover");
        toggle.setSprites(() -> ship.diving() ? down : up, () -> ship.diving() ? downHover : upHover, () -> up);
        toggle.addPressListener((x, y) -> send(ship, HelmMessage.Action.SUBMERGE));
        var hint = new Tooltip(() -> text(ship.diving() ? "surface" : "submerge"));
        hint.setDelay(0);
        ui.body().e(hint, tip -> {
            tip.layout().fixedSize(32, 32);
            tip.fillSlot(Tooltip.CONTENT_SLOT, slot -> slot.e(toggle, button -> button.layout().fixedSize(32, 32)));
        });
    }

    private void send(Vessel ship, HelmMessage.Action action) {
        new HelmMessage(ship.getId(), action).sendToServer();
        if (action == HelmMessage.Action.DOCK) onClose();
    }
}
