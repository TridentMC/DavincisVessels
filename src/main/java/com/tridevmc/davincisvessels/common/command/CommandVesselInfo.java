package com.tridevmc.davincisvessels.common.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.entity.VesselCapabilities;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

public class CommandVesselInfo {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("dvinfo").executes(CommandVesselInfo::execute));
    }

    private static int execute(CommandContext<CommandSourceStack> d) throws CommandSyntaxException {
        ServerPlayer player = d.getSource().getPlayerOrException();

        if (player.getVehicle() instanceof EntityVessel vessel) {
            VesselCapabilities capabilities = (VesselCapabilities) vessel.getMovingWorldCapabilities();
            float f = 100F * capabilities.getBalloonCount() / capabilities.getBlockCount();
            d.getSource().sendSuccess(() -> Component.literal("Vessel information").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
            send(d, "Airvessel: %b", capabilities.canFly());
            send(d, "Position: %.2f, %.2f, %.2f", vessel.getX(), vessel.getY(), vessel.getZ());
            send(d, "Speed: %.2f km/h", vessel.getHorizontalVelocity() * 20 * 3.6F);
            send(d, "Block count: %d", capabilities.getBlockCount());
            send(d, "Balloon count: %d", capabilities.getBalloonCount());
            send(d, "Balloon percentage: %.0f%%", f);
            return 1;
        } else {
            d.getSource().sendFailure(Component.literal("Not steering a vessel, no information to gather."));
            return -1;
        }
    }

    private static void send(CommandContext<CommandSourceStack> d, String format, Object... args) {
        d.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ENGLISH, format, args)), true);
    }
}
