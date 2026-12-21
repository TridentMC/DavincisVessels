package com.tridevmc.davincisvessels.client;

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.davincisvessels.EngineMenu;
import static com.tridevmc.davincisvessels.client.VesselPanel.text;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class EngineScreen extends ComposedUIContainer<EngineMenu> {
    EngineScreen(EngineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        VesselPanel.open(scope, frame -> frame.panel(ui -> {
            ui.label(() -> text("engine"));
            ui.slots(getMenu(), 0, 4, 2);
            ui.inventory(getMenu(), 4);
        }));
    }
}
