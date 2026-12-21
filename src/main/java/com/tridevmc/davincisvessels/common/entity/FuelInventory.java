package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.List;
import java.util.stream.IntStream;

final class FuelInventory {
    private final EntityVessel vessel;
    private final HashMap<Integer, ShipEngine> engines = new HashMap<>();
    private List<Integer> indices = List.of();

    FuelInventory(EntityVessel vessel) {
        this.vessel = vessel;
    }

    void install(MobileChunk hull) {
        engines.clear();
        indices = IntStream.range(0, hull.parts().size())
                .filter(i -> hull.parts().get(i).state().is(DavincisVesselsMod.CONTENT.blockEngine.get()))
                .boxed().toList();
    }

    private ShipEngine engineAt(ServerLevel level, int index) {
        return engines.computeIfAbsent(index, i -> new ShipEngine(level,
                vessel.blockPosition().offset(vessel.getMobileChunk().parts().get(i).offset()), vessel.getMobileChunk().parts().get(i)));
    }

    int refuel(ServerLevel level) {
        for (int i : indices) {
            var part = vessel.getMobileChunk().parts().get(i);
            var result = engineAt(level, i).burn(level, part);
            if (result.isEmpty()) continue;
            vessel.replacePart(i, result.get().engine());
            return result.get().ticks();
        }
        return 0;
    }
}
