package com.tridevmc.movingworld.common;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class CommonProxy {

    public Level getWorld(ResourceKey<Level> dim) {
        MinecraftServer currentServer = ServerLifecycleHooks.getCurrentServer();
        return currentServer.getLevel(dim);
    }

}
