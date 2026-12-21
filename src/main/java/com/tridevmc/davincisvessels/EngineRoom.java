package com.tridevmc.davincisvessels;

import com.tridevmc.movingworld.api.MobileStructure;

import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.List;
import java.util.stream.IntStream;

final class EngineRoom {
    private final Vessel vessel;
    private final HashMap<Integer, ShipEngine> engines = new HashMap<>();
    private List<Integer> indices = List.of();

    EngineRoom(Vessel vessel) {
        this.vessel = vessel;
    }

    void install(MobileStructure hull) {
        engines.clear();
        indices = IntStream.range(0, hull.parts().size())
                .filter(i -> hull.parts().get(i).state().is(DavincisVessels.ENGINE.get()))
                .boxed().toList();
    }

    private ShipEngine engineAt(ServerLevel level, int index) {
        return engines.computeIfAbsent(index, i -> new ShipEngine(level,
                vessel.blockPosition().offset(vessel.hull().parts().get(i).offset()), vessel.hull().parts().get(i)));
    }

    int refuel(ServerLevel level) {
        for (int i : indices) {
            var part = vessel.hull().parts().get(i);
            var result = engineAt(level, i).burn(level, part);
            if (result.isEmpty()) continue;
            vessel.replacePart(i, result.get().engine());
            return result.get().ticks();
        }
        return 0;
    }
}
