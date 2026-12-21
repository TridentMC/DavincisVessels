package com.tridevmc.davincisvessels.client.control;

import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.network.message.ControlInputMessage;
import com.tridevmc.davincisvessels.common.network.message.HelmActionMessage;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Objects;

public final class VesselKeyHandler {
    private final DavincisKeybinds keybinds;
    private int vesselId = -1;
    private int lift;
    private int look;
    private boolean braking;

    public VesselKeyHandler(DavincisKeybinds keybinds) {
        this.keybinds = keybinds;
    }

    public void updateControl(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        boolean open = keybinds.kbVesselInv.consumeClick();
        boolean snap = keybinds.kbAlign.consumeClick();
        boolean land = keybinds.kbDisassemble.consumeClick();
        if (Objects.isNull(client.player) || !(client.player.getVehicle() instanceof EntityVessel ship)
                || !Objects.equals(ship.getFirstPassenger(), client.player)) {
            vesselId = -1;
            return;
        }
        boolean active = Objects.isNull(client.gui.screen());
        int nextLift = active ? Boolean.compare(keybinds.kbUp.isDown(), keybinds.kbDown.isDown()) : 0;
        boolean nextBrake = active && keybinds.kbBrake.isDown();
        int nextLook = Math.round(Mth.wrapDegrees(client.player.getYRot() - ship.pose(1).pilotYaw()));
        if (ship.getId() != vesselId || lift != nextLift || braking != nextBrake || look != nextLook) {
            look = nextLook;
            vesselId = ship.getId();
            lift = nextLift;
            braking = nextBrake;
            new ControlInputMessage(vesselId, lift, braking, look).sendToServer();
        }
        if (!active) return;
        if (land) new HelmActionMessage(ship.getId(), HelmActionMessage.Action.DOCK).sendToServer();
        else if (snap) new HelmActionMessage(ship.getId(), HelmActionMessage.Action.ALIGN).sendToServer();
        else if (open) new HelmActionMessage(ship.getId(), HelmActionMessage.Action.INVENTORY).sendToServer();
    }
}
