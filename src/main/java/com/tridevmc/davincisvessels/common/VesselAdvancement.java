package com.tridevmc.davincisvessels.common;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

public enum VesselAdvancement {
    ASSEMBLE, FAILURE, MOUNT, FLY, SUBMERSE;

    private final Identifier id = Identifier.fromNamespaceAndPath(DavincisVesselsMod.MOD_ID, name().toLowerCase(Locale.ROOT));

    public void award(ServerPlayer player) {
        var advancement = player.level().getServer().getAdvancements().get(id);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "triggered");
        }
    }
}
