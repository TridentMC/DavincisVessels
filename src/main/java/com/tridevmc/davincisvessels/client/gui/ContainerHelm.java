package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;

public class ContainerHelm extends ContainerPlayerInventory {
    public final TileHelm helm;
    public final Player player;

    public ContainerHelm(int window, TileHelm helm, Player player) {
        super(window);
        this.helm = helm;
        this.player = player;

        bindPlayerInventory(player.getInventory());
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(helm, player);
    }
}
