package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Tooltip;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import com.tridevmc.davincisvessels.common.LanguageEntries;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.network.message.RequestSubmerseMessage;
import com.tridevmc.movingworld.common.network.MovingWorldClientAction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiVessel extends ComposedUIContainer<ContainerVessel> {
    public final EntityVessel vessel;

    private final Button btnDisassemble = new Button(false);

    public GuiVessel(ContainerVessel container, Inventory inventory, Component title) {
        super(container, inventory, title);
        this.vessel = container.vessel;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (vessel.tickCount % 5 == 0) {
            btnDisassemble.setEnabled(vessel.getDisassembler().canDisassemble(vessel.getAssemblyInteractor()));
        }
    }

    @Override
    protected void compose(ICompositionScope scope) {
        VesselPanel.open(scope, frame -> {
            frame.panel(ui -> {
                Font font = Minecraft.getInstance().font;
                String title = Component.translatable(LanguageEntries.GUI_VESSELINV_TITLE).getString() + " - " + vessel.getInfo().getName();
                ui.label(() -> Component.literal(font.width(title) <= 160 ? title : font.plainSubstrByWidth(title, 150) + "..."));
                ui.button(100, btnDisassemble, () -> Component.translatable(LanguageEntries.GUI_VESSELINV_DECOMPILE), () -> {
                    MovingWorldClientAction.DISASSEMBLE.sendToServer(vessel);
                    onClose();
                });
                ui.button(100, LanguageEntries.GUI_VESSELINV_ALIGN, () -> MovingWorldClientAction.ALIGN.sendToServer(vessel));
                ui.inventory(getMenu(), 0);
            });
            if (vessel.canSubmerge()) {
                submersible(frame);
            }
        });
    }

    private void submersible(VesselPanel ui) {
        Button btnSubmersible = new Button();
        IScreenSprite up = VesselPanel.sprite("surfaced");
        IScreenSprite down = VesselPanel.sprite("submerged");
        IScreenSprite upHover = VesselPanel.sprite("surfaced_hover");
        IScreenSprite downHover = VesselPanel.sprite("submerged_hover");
        btnSubmersible.setSprites(() -> vessel.getSubmerge() ? down : up, () -> vessel.getSubmerge() ? downHover : upHover, () -> up);
        btnSubmersible.addPressListener((mX, mY) -> new RequestSubmerseMessage(vessel, !vessel.getSubmerge()).sendToServer());
        Tooltip hint = new Tooltip(() -> Component.translatable(vessel.getSubmerge()
                ? LanguageEntries.GUI_VESSELINV_SURFACE : LanguageEntries.GUI_VESSELINV_SUBMERSE));
        hint.setDelay(0);
        ui.body().e(hint, tip -> {
            tip.layout().fixedSize(32, 32);
            tip.fillSlot(Tooltip.CONTENT_SLOT, slot -> slot.e(btnSubmersible, button -> button.layout().fixedSize(32, 32)));
        });
    }
}
