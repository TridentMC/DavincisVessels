package com.tridevmc.davincisvessels.client.control;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import java.util.List;

public final class DavincisKeybinds {
    public final KeyMapping kbUp = key("up", InputConstants.KEY_X);
    public final KeyMapping kbDown = key("down", InputConstants.KEY_Z);
    public final KeyMapping kbBrake = key("brake", InputConstants.KEY_C);
    public final KeyMapping kbAlign = key("align", InputConstants.KEY_EQUALS);
    public final KeyMapping kbDisassemble = key("decompile", InputConstants.KEY_BACKSLASH);
    public final KeyMapping kbVesselInv = key("vesselinv", InputConstants.KEY_K);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.davincisvessels." + name, code, KeyMapping.Category.MISC);
    }

    public void register(RegisterKeyMappingsEvent event) {
        List.of(kbUp, kbDown, kbBrake, kbAlign, kbDisassemble, kbVesselInv).forEach(event::register);
    }
}
