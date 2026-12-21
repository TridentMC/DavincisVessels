package com.tridevmc.davincisvessels;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.compound.network.message.RegisteredMessage;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

@RegisteredMessage(destination = LogicalSide.SERVER, channel = DavincisVessels.ID)
public final class RenameMessage extends Message {
    public int menuId;
    public String name = "";

    public RenameMessage() {}

    public RenameMessage(int menuId, String name) {
        this.menuId = menuId;
        this.name = name;
    }

    @Override
    public void handle(Player player) {
        if (player instanceof ServerPlayer pilot && pilot.containerMenu instanceof HelmMenu menu
                && menu.containerId == menuId && !name.isBlank() && name.length() <= 32
                && name.codePoints().noneMatch(Character::isISOControl)) {
            menu.rename(pilot, name.strip());
        }
    }
}
