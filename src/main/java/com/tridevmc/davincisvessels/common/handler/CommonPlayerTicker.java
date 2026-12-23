package com.tridevmc.davincisvessels.common.handler;

import com.tridevmc.davincisvessels.common.entity.EntityParachute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class CommonPlayerTicker {
    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post e) {
        Player player = e.getEntity();
        if (player.getVehicle() instanceof EntityParachute && player.getVehicle().tickCount < 40) {
            if (player.isShiftKeyDown()) {
                player.setShiftKeyDown(false);
            }
        }
    }
}
