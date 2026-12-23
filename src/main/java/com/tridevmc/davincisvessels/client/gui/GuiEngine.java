package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.common.LanguageEntries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiEngine extends ComposedUIContainer<ContainerEngine> {
    public GuiEngine(ContainerEngine container, Inventory inventory, Component title) {
        super(container, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        VesselPanel.open(scope, frame -> frame.panel(ui -> {
            ui.label(() -> Component.translatable(LanguageEntries.GUI_ENGINE_TITLE));
            ui.slots(getMenu(), 0, 4, 2);
            ui.inventory(getMenu(), 4);
        }));
    }
}
