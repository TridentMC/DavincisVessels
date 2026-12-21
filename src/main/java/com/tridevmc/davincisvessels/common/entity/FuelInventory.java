package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.tileentity.TileEngine;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

final class FuelInventory {
    private final EntityVessel vessel;
    private final Map<Integer, TileEngine> engines = new LinkedHashMap<>();

    FuelInventory(EntityVessel vessel) {
        this.vessel = vessel;
    }

    void install(ServerLevel level, MobileChunk hull) {
        engines.clear();
        for (int i = 0; i < hull.parts().size(); i++) {
            var part = hull.parts().get(i);
            if (!part.state().is(DavincisVesselsMod.CONTENT.blockEngine.get())) continue;
            var engine = new TileEngine(vessel.blockPosition().offset(part.offset()), part.state());
            engine.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(),
                    part.data().orElseThrow()));
            engines.put(i, engine);
        }
    }

    int refuel(ServerLevel level) {
        for (var entry : engines.entrySet()) {
            int i = entry.getKey();
            var part = vessel.getMobileChunk().parts().get(i);
            var engine = entry.getValue();
            int ticks = engine.burn(level);
            if (ticks == 0) continue;
            vessel.replacePart(i, new LocatedBlock(part.offset(), part.state(),
                    Optional.of(engine.saveWithFullMetadata(level.registryAccess()))));
            return ticks;
        }
        return 0;
    }
}
