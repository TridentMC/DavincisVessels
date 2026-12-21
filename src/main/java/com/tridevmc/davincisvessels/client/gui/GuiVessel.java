package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Tooltip;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.network.message.HelmActionMessage;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Objects;

import static com.tridevmc.davincisvessels.client.gui.VesselPanel.text;

public final class GuiVessel extends ComposedUIContainer<ContainerVessel> {
    private final Button disassemble = new Button(false);

    public GuiVessel(ContainerVessel menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        disassemble.setEnabled(getMenu().canDisassemble());
    }

    @Override
    protected void compose(ICompositionScope scope) {
        if (!(Minecraft.getInstance().player.getVehicle() instanceof EntityVessel ship)) return;
        VesselPanel.open(scope, frame -> {
            frame.panel(ui -> {
                var font = Minecraft.getInstance().font;
                var title = getTitle().getString();
                ui.label(() -> font.width(title) <= 160 ? getTitle()
                        : Component.literal(font.plainSubstrByWidth(title, 150) + "..."));
                ui.button(100, disassemble, () -> text("vesselinv.decompile"), () -> send(ship, HelmActionMessage.Action.DOCK));
                ui.button(100, "vesselinv.align", () -> send(ship, HelmActionMessage.Action.ALIGN));
                ui.inventory(getMenu(), 0);
            });
            if (ship.canSubmerge()) submersion(frame, ship);
        });
    }

    private void submersion(VesselPanel ui, EntityVessel ship) {
        var toggle = new Button();
        var up = VesselPanel.sprite("surfaced");
        var down = VesselPanel.sprite("submerged");
        var upHover = VesselPanel.sprite("surfaced_hover");
        var downHover = VesselPanel.sprite("submerged_hover");
        toggle.setSprites(() -> ship.getSubmerge() ? down : up, () -> ship.getSubmerge() ? downHover : upHover, () -> up);
        toggle.addPressListener((x, y) -> send(ship, HelmActionMessage.Action.SUBMERGE));
        var hint = new Tooltip(() -> text(ship.getSubmerge() ? "vesselinv.surface" : "vesselinv.submerge"));
        hint.setDelay(0);
        ui.body().e(hint, tip -> {
            tip.layout().fixedSize(32, 32);
            tip.fillSlot(Tooltip.CONTENT_SLOT, slot -> slot.e(toggle, button -> button.layout().fixedSize(32, 32)));
        });
    }

    private void send(EntityVessel ship, HelmActionMessage.Action action) {
        new HelmActionMessage(ship.getId(), action).sendToServer();
        if (Objects.equals(action, HelmActionMessage.Action.DOCK)) onClose();
    }
}
