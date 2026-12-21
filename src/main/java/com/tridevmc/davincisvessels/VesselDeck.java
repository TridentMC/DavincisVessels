package com.tridevmc.davincisvessels;

import com.tridevmc.movingworld.api.MobileStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

record VesselDeck(Vec3 pilot, List<BlockPos> seats, List<BlockPos> crates) {
    static final VesselDeck EMPTY = new VesselDeck(Vec3.ZERO, List.of(), List.of());

    static VesselDeck from(MobileStructure hull, int heading) {
        var aft = new Vec3(0, 0, 1).yRot((float) Math.toRadians(-heading));
        var behind = BlockPos.containing(aft.add(.5, 0, .5));
        var seats = offsets(hull, DavincisVessels.SEAT.get());
        var pilot = aft.scale(.94).add(0, seats.contains(behind) ? .38 : .12, 0);
        return new VesselDeck(pilot, seats.stream().filter(pos -> !pos.equals(behind)).toList(),
                offsets(hull, DavincisVessels.CRATE.get()));
    }

    private static List<BlockPos> offsets(MobileStructure hull, Block block) {
        return hull.parts().stream().filter(part -> part.state().is(block))
                .map(MobileStructure.Part::offset).toList();
    }

    void loadCrates(ServerLevel level, Vessel vessel) {
        for (var offset : crates) {
            var area = new AABB(vessel.blockPosition().offset(offset)).expandTowards(0, 1.5, 0);
            for (var mob : level.getEntitiesOfClass(Mob.class, area)) {
                if (!mob.isPassenger() && !mob.isVehicle() && mob.startRiding(vessel)) break;
            }
        }
    }

    boolean accepts(Entity passenger, List<Entity> aboard) {
        if (passenger instanceof Mob) {
            return aboard.stream().filter(Mob.class::isInstance).count() < crates.size();
        }
        return passenger instanceof Player && aboard.stream().filter(Player.class::isInstance).count() <= seats.size();
    }

    Vec3 attachment(Entity passenger, List<Entity> aboard) {
        boolean cargo = passenger instanceof Mob;
        int index = cargo ? 0 : -1;
        for (var other : aboard) {
            if (other == passenger) break;
            if ((other instanceof Mob) == cargo) index++;
        }
        var positions = cargo ? crates : seats;
        if (index < 0 || index >= positions.size()) return pilot;
        return Vec3.atLowerCornerOf(positions.get(index)).add(0, cargo ? .25 : .55, 0);
    }
}
