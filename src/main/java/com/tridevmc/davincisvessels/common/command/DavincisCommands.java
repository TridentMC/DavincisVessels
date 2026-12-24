package com.tridevmc.davincisvessels.common.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class DavincisCommands {
    public static void register(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> dispatcher = e.getDispatcher();
        CommandDisassembleNear.register(dispatcher);
        CommandDisassembleVessel.register(dispatcher);
        CommandDVTP.register(dispatcher);
        CommandVesselInfo.register(dispatcher);
    }
}
