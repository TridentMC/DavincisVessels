package com.tridevmc.davincisvessels.client;

import com.tridevmc.davincisvessels.HelmMessage;
import com.tridevmc.davincisvessels.PilotInputMessage;
import com.tridevmc.davincisvessels.Vessel;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import java.util.List;

final class PilotKeys {
    private final KeyMapping ascend = key("ascend", InputConstants.KEY_X);
    private final KeyMapping descend = key("descend", InputConstants.KEY_Z);
    private final KeyMapping brake = key("brake", InputConstants.KEY_C);
    private final KeyMapping align = key("align", InputConstants.KEY_EQUALS);
    private final KeyMapping dock = key("dock", InputConstants.KEY_BACKSLASH);
    private final KeyMapping helm = key("helm", InputConstants.KEY_K);
    private int vesselId = -1;
    private int lift;
    private int look;
    private boolean braking;

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.davincisvessels." + name, code, KeyMapping.Category.MISC);
    }

    void register(RegisterKeyMappingsEvent event) {
        List.of(ascend, descend, brake, align, dock, helm).forEach(event::register);
    }

    void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        boolean open = helm.consumeClick();
        boolean snap = align.consumeClick();
        boolean land = dock.consumeClick();
        if (client.player == null || !(client.player.getVehicle() instanceof Vessel ship)
                || ship.getFirstPassenger() != client.player) {
            vesselId = -1;
            return;
        }
        boolean active = client.gui.screen() == null;
        int nextLift = active ? Boolean.compare(ascend.isDown(), descend.isDown()) : 0;
        boolean nextBrake = active && brake.isDown();
        int nextLook = Math.round(net.minecraft.util.Mth.wrapDegrees(client.player.getYRot() - ship.pose(1).pilotYaw()));
        if (ship.getId() != vesselId || lift != nextLift || braking != nextBrake || look != nextLook) {
            look = nextLook;
            vesselId = ship.getId();
            lift = nextLift;
            braking = nextBrake;
            new PilotInputMessage(vesselId, lift, braking, look).sendToServer();
        }
        if (!active) return;
        if (land) new HelmMessage(ship.getId(), HelmMessage.Action.DOCK).sendToServer();
        else if (snap) new HelmMessage(ship.getId(), HelmMessage.Action.ALIGN).sendToServer();
        else if (open) new HelmMessage(ship.getId(), HelmMessage.Action.INVENTORY).sendToServer();
    }
}
