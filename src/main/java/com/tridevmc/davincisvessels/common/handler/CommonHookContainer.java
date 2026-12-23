package com.tridevmc.davincisvessels.common.handler;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.content.block.BlockHelm;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.tileentity.TileCrate;
import com.tridevmc.davincisvessels.common.tileentity.TileEntitySecuredBed;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.event.DisassembleBlockEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;

import java.util.Objects;

public class CommonHookContainer {
    @SubscribeEvent
    public void onInteractWithEntity(PlayerInteractEvent.EntityInteract event) {
        BlockEntity te = event.getLevel().getBlockEntity(event.getTarget().blockPosition());
        if (te instanceof TileCrate crate && Objects.equals(crate.getContainedEntity(), event.getTarget())) {
            crate.releaseEntity();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerSpawnSet(PlayerSetSpawnEvent e) {
        TileEntitySecuredBed bed = ConnectionHandler.playerBedMap.get(e.getEntity().getUUID());
        if (bed != null && !bed.getBlockPos().equals(e.getNewSpawn())) {
            //Spawn for the player is changing and they use a secured bed, clear the map of the player.
            ConnectionHandler.playerBedMap.remove(e.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public void onDisassembleBlock(DisassembleBlockEvent event) {
        // Used to transform user position when a vessel is disassembled.
        if (event.movingWorld instanceof EntityVessel vessel) {
            LocatedBlock lb = event.block;
            if (lb.state.getBlock() == DavincisVesselsMod.CONTENT.blockHelm) {
                Entity passenger = vessel.controllingPassenger != null ? vessel.controllingPassenger : vessel.prevRiddenByEntity;

                if (passenger != null) {
                    BlockPos position = lb.pos.relative(lb.state.getValue(BlockHelm.FACING));
                    passenger.stopRiding();
                    passenger.teleportTo(position.getX() + 0.5D, position.getY() + 0.5D, position.getZ() + 0.5D);
                }
            } else if (DavincisVesselsMod.BLOCK_CONFIG.isSeat(lb.state.getBlock())) {
                vessel.capabilities.getSeats().stream().filter(s -> s.getChunkPos().equals(lb.posNoOffset)).findFirst().ifPresent(matchingSeat -> {
                    Entity passenger = matchingSeat.getFirstPassenger();
                    if (passenger != null) {
                        passenger.stopRiding();
                        passenger.teleportTo(lb.pos.getX() + 0.5D, lb.pos.getY() + 0.5D, lb.pos.getZ() + 0.5D);
                    }
                });
            }
        }
    }
}
