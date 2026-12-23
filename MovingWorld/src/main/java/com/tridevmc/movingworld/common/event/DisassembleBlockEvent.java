package com.tridevmc.movingworld.common.event;

import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;

public class DisassembleBlockEvent extends Event {

    public final Entity movingWorld;
    public final LocatedBlock block;

    public DisassembleBlockEvent(Entity movingWorld, LocatedBlock block) {
        this.movingWorld = movingWorld;
        this.block = block;
    }
}
