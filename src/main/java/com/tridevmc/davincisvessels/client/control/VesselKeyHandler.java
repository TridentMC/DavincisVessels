package com.tridevmc.davincisvessels.client.control;

import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.network.message.OpenGuiMessage;
import com.tridevmc.movingworld.common.network.MovingWorldClientAction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

public class VesselKeyHandler {
    private final DavincisKeybinds keybinds;

    public VesselKeyHandler(DavincisKeybinds cfg) {
        this.keybinds = cfg;
    }

    @SubscribeEvent
    public void updateControl(ClientTickEvent.Pre e) {
        // Clicks have to be consumed every tick so they don't queue up while the player isn't piloting.
        boolean openInventory = this.keybinds.kbVesselInv.consumeClick();
        boolean disassemble = this.keybinds.kbDisassemble.consumeClick();
        boolean align = this.keybinds.kbAlign.consumeClick();

        Player player = Minecraft.getInstance().player;
        if (player == null || !(player.getVehicle() instanceof EntityVessel vessel)) {
            return;
        }
        if (openInventory) {
            new OpenGuiMessage(vessel.getId()).sendToServer();
        }
        if (disassemble) {
            MovingWorldClientAction.DISASSEMBLE.sendToServer(vessel);
        }
        if (align) {
            MovingWorldClientAction.ALIGN.sendToServer(vessel);
        }

        int c = this.getControlCode();
        if (c != vessel.getController().getVesselControl()) {
            vessel.getController().updateControl(vessel, player, c);
        }
    }

    public int getControlCode() {
        if (this.keybinds.kbAlign.isDown()) return 4;
        if (this.keybinds.kbBrake.isDown()) return 3;
        int vert = 0;
        if (this.keybinds.kbUp.isDown()) vert++;
        if (this.keybinds.kbDown.isDown()) vert--;
        return vert == 0 ? 0 : vert < 0 ? 1 : 2;
    }
}
