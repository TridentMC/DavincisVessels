package com.tridevmc.davincisvessels.common.handler;

import com.tridevmc.davincisvessels.common.entity.EntityParachute;
import com.tridevmc.davincisvessels.common.entity.EntitySeat;
import com.tridevmc.davincisvessels.common.entity.EntityVessel;
import com.tridevmc.davincisvessels.common.tileentity.TileEntitySecuredBed;
import com.tridevmc.movingworld.common.util.Vec3dMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ConnectionHandler {

    public static Map<UUID, TileEntitySecuredBed> playerBedMap = new HashMap<>();

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        playerBedMap.clear();
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            handleParachuteLogout(event);

            if (player.getVehicle() instanceof EntityVessel vessel && !player.level().getServer().isSingleplayer()) {
                vessel.disassemble(true);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            handleParachuteLogin(event);
            handleBedLogin(event);
        }
    }

    private void handleBedLogin(PlayerEvent.PlayerLoggedInEvent event) {
        TileEntitySecuredBed bed = playerBedMap.get(event.getEntity().getUUID());
        if (bed != null) {
            bed.moveBed(bed.getBlockPos());
        }
    }

    private void handleParachuteLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        Level worldObj = player.level();
        if (player.getPersistentData().getBooleanOr("reqParachute", false)) {
            CompoundTag nbt = player.getPersistentData().getCompoundOrEmpty("parachuteInfo");

            Vec3dMod vec = readVec(nbt, "vec");
            Vec3dMod vesselVec = readVec(nbt, "vessel");
            Vec3dMod motionVec = readVec(nbt, "motion");

            EntityParachute parachute = new EntityParachute(worldObj, player, vec, vesselVec, motionVec);
            if (worldObj.addFreshEntity(parachute)) {
                player.startRiding(parachute);
            }

            player.getPersistentData().remove("parachuteInfo");
            player.getPersistentData().putBoolean("reqParachute", false);
        }
    }

    private void handleParachuteLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player.getVehicle() instanceof EntitySeat seat) {
            EntityVessel vessel = seat.getVessel();

            player.stopRiding();
            if (vessel != null && seat.getChunkPos() != null) {
                CompoundTag nbt = new CompoundTag();

                Vec3dMod vec = new Vec3dMod(seat.getChunkPos().getX() - vessel.getMobileChunk().getCenterX(),
                        seat.getChunkPos().getY() - vessel.getMobileChunk().minY(),
                        seat.getChunkPos().getZ() - vessel.getMobileChunk().getCenterZ());
                vec = vec.rotateAroundY((float) Math.toRadians(vessel.getYRot()));

                writeVec(nbt, "vec", vec);
                writeVec(nbt, "vessel", vessel.position());
                writeVec(nbt, "motion", vessel.getDeltaMovement());
                player.getPersistentData().put("parachuteInfo", nbt);
                player.getPersistentData().putBoolean("reqParachute", true);
            }
        }
    }

    private static Vec3dMod readVec(CompoundTag nbt, String name) {
        return new Vec3dMod(nbt.getDoubleOr(name + "X", 0), nbt.getDoubleOr(name + "Y", 0), nbt.getDoubleOr(name + "Z", 0));
    }

    private static void writeVec(CompoundTag nbt, String name, Vec3 vec) {
        nbt.putDouble(name + "X", vec.x);
        nbt.putDouble(name + "Y", vec.y);
        nbt.putDouble(name + "Z", vec.z);
    }

}
