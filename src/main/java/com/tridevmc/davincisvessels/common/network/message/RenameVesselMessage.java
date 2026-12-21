package com.tridevmc.davincisvessels.common.network.message;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.davincisvessels.client.gui.ContainerHelm;
import com.tridevmc.davincisvessels.DavincisVesselsMod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

@RegisteredMessage(destination = LogicalSide.SERVER, channel = DavincisVesselsMod.MOD_ID)
public final class RenameVesselMessage extends Message {
    public int menuId;
    public String name = "";

    public RenameVesselMessage() {}

    public RenameVesselMessage(int menuId, String name) {
        this.menuId = menuId;
        this.name = name;
    }

    @Override
    public void handle(Player player) {
        if (player instanceof ServerPlayer pilot && pilot.containerMenu instanceof ContainerHelm menu
                && menu.containerId == menuId && !name.isBlank() && name.length() <= 32
                && name.codePoints().noneMatch(Character::isISOControl)) {
            menu.rename(pilot, name.strip());
        }
    }
}
