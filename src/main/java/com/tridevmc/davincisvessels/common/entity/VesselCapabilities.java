package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.content.block.BlockBalloon;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.util.FloodFiller;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class VesselCapabilities {
    private final List<BlockPos> seats = new ArrayList<>();
    private final List<BlockPos> crates = new ArrayList<>();
    private Vec3 pilot = Vec3.ZERO;
    private boolean canFly;
    private boolean canSubmerge;
    int heading;
    int keel;
    int draft = 1;
    boolean gauge;
    boolean extended;

    VesselCapabilities(MobileChunk chunk) {
        if (chunk.parts().isEmpty()) return;
        var content = DavincisVesselsMod.CONTENT;
        int balloons = 0;
        for (var part : chunk.parts()) {
            var state = part.state();
            keel = Math.min(keel, part.offset().getY());
            if (state.is(content.blockHelm.get())) {
                heading = Math.floorMod((int) state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot(), 360);
            } else if (state.is(content.blockSeat.get())) {
                seats.add(part.offset());
            } else if (state.is(content.blockCrate.get())) {
                crates.add(part.offset());
            } else if (state.getBlock() instanceof BlockBalloon) {
                balloons++;
            } else if (state.is(content.blockFloater.get())) {
                draft = 0;
            } else if (state.is(content.blockGauge.get())) {
                gauge = true;
            } else if (state.is(content.blockGaugeExtended.get())) {
                extended = true;
            }
        }
        canFly = balloons * 5 >= chunk.parts().size() * 2;
        canSubmerge = !canFly && FloodFiller.canSubmerge(chunk);
        var aft = new Vec3(0, 0, 1).yRot((float) Math.toRadians(-heading));
        var behind = BlockPos.containing(aft.add(.5, 0, .5));
        pilot = aft.scale(.94).add(0, seats.remove(behind) ? .38 : .12, 0);
    }

    public boolean canFly() { return canFly; }
    public boolean canSubmerge() { return canSubmerge; }

    void loadCrates(ServerLevel level, EntityVessel vessel) {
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
            if (Objects.equals(other, passenger)) break;
            if ((other instanceof Mob) == cargo) index++;
        }
        var positions = cargo ? crates : seats;
        if (index < 0 || index >= positions.size()) return pilot;
        return Vec3.atLowerCornerOf(positions.get(index)).add(0, cargo ? .25 : .55, 0);
    }
}
