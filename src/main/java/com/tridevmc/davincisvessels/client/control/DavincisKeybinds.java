package com.tridevmc.davincisvessels.client.control;

import com.mojang.blaze3d.platform.InputConstants;
import com.tridevmc.davincisvessels.common.LanguageEntries;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import java.util.List;

public class DavincisKeybinds {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath("davincisvessels", "main"));

    public final KeyMapping kbUp = new KeyMapping(LanguageEntries.KEY_ASCENT, InputConstants.KEY_X, CATEGORY);
    public final KeyMapping kbDown = new KeyMapping(LanguageEntries.KEY_DESCENT, InputConstants.KEY_Z, CATEGORY);
    public final KeyMapping kbBrake = new KeyMapping(LanguageEntries.KEY_BRAKE, InputConstants.KEY_C, CATEGORY);
    public final KeyMapping kbAlign = new KeyMapping(LanguageEntries.KEY_ALIGN, InputConstants.KEY_EQUALS, CATEGORY);
    public final KeyMapping kbDisassemble = new KeyMapping(LanguageEntries.KEY_DISASSEMBLE, InputConstants.KEY_BACKSLASH, CATEGORY);
    public final KeyMapping kbVesselInv = new KeyMapping(LanguageEntries.KEY_INV, InputConstants.KEY_K, CATEGORY);

    public void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        List.of(kbUp, kbDown, kbBrake, kbAlign, kbDisassemble, kbVesselInv).forEach(event::register);
    }

}
