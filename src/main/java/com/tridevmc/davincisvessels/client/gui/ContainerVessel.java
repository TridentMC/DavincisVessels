package com.tridevmc.davincisvessels.client.gui;

import com.tridevmc.davincisvessels.common.entity.EntitySeat;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import net.minecraft.world.entity.player.Player;

import java.util.Objects;

public class ContainerVessel extends ContainerPlayerInventory {
    public final EntityVessel vessel;
    public final Player player;

    public ContainerVessel(int window, EntityVessel vessel, Player player) {
        super(window);
        this.vessel = vessel;
        this.player = player;

        bindPlayerInventory(player.getInventory());
    }

    @Override
    public boolean stillValid(Player player) {
        return Objects.equals(player.getVehicle(), vessel)
                || player.getVehicle() instanceof EntitySeat seat && Objects.equals(seat.getVessel(), vessel);
    }
}
