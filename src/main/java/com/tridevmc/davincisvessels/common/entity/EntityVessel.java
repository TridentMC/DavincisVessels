package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.client.gui.ContainerVessel;
import com.tridevmc.davincisvessels.common.content.block.BlockAnchorPoint;
import com.tridevmc.davincisvessels.common.content.block.BlockBalloon;
import com.tridevmc.davincisvessels.common.control.Banking;
import com.tridevmc.davincisvessels.common.control.VesselControllerCommon;
import com.tridevmc.davincisvessels.common.network.message.HelmActionMessage;
import com.tridevmc.davincisvessels.common.tileentity.TileAnchorPoint;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkDisassembler;
import com.tridevmc.movingworld.common.chunk.CompressedChunkData;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.util.FloodFiller;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Optional;
import java.util.List;
import java.util.Objects;

public final class EntityVessel extends Entity {
    private MobileChunk hull = new MobileChunk(List.of());
    private final VesselControllerCommon motion = new VesselControllerCommon();
    private int heading;
    private static final EntityDataAccessor<Integer> PILOT_LOOK =
            SynchedEntityData.defineId(EntityVessel.class, EntityDataSerializers.INT);
    private int lastPilotTick = -1;
    private int keyLift;
    private boolean braking;
    private VesselCapabilities deck = VesselCapabilities.EMPTY;
    private final Banking banking = new Banking();
    private static final EntityDataAccessor<Float> BANK_TARGET =
            SynchedEntityData.defineId(EntityVessel.class, EntityDataSerializers.FLOAT);
    private boolean airborne;
    private int keel;
    private int draft;
    private int fuel;
    private boolean gauge;
    private boolean extended;
    private final FuelInventory engines = new FuelInventory(this);
    private static final EntityDataAccessor<Boolean> DIVING =
            SynchedEntityData.defineId(EntityVessel.class, EntityDataSerializers.BOOLEAN);
    private boolean submersible;

    public boolean getSubmerge() { return entityData.get(DIVING); }
    public boolean canSubmerge() { return submersible; }

    public EntityVessel(EntityType<? extends EntityVessel> type, Level level) {
        super(type, level);
    }

    public MobileChunk getMobileChunk() {
        return hull;
    }

    public boolean canFly() {
        return airborne;
    }

    public void setMobileChunk(MobileChunk structure) {
        engines.install(structure);
        heading = structure.parts().stream().filter(part -> part.state().is(DavincisVesselsMod.CONTENT.blockHelm.get()))
                .map(part -> part.state().getValue(BlockStateProperties.HORIZONTAL_FACING))
                .mapToInt(direction -> Math.floorMod((int) direction.toYRot(), 360))
                .findFirst().orElse(0);
        hull = structure;
        gauge = hasBlock(DavincisVesselsMod.CONTENT.blockGauge.get());
        extended = hasBlock(DavincisVesselsMod.CONTENT.blockGaugeExtended.get());
        deck = VesselCapabilities.from(hull, heading);
        if (level().isClientSide() && getFirstPassenger() instanceof Player pilot) faceBow(pilot);
        keel = hull.parts().stream().mapToInt(p -> p.offset().getY()).min().orElse(0);
        draft = hull.parts().stream().anyMatch(p -> p.state().is(DavincisVesselsMod.CONTENT.blockFloater.get())) ? 0 : 1;
        long balloons = hull.parts().stream()
                .filter(part -> part.state().getBlock() instanceof BlockBalloon).count();
        airborne = balloons * 5 >= hull.parts().size() * 2;
        submersible = !airborne && FloodFiller.canSubmerge(hull);
    }

    private boolean hasBlock(Block block) {
        return hull.parts().stream().anyMatch(part -> part.state().is(block));
    }

    void replacePart(int index, LocatedBlock part) {
        var parts = new ArrayList<>(hull.parts());
        parts.set(index, part);
        hull = new MobileChunk(parts);
    }

    public void loadCrates(ServerLevel level) {
        deck.loadCrates(level, this);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (Objects.equals(passenger, getFirstPassenger()) && passenger instanceof Player player) faceBow(player);
    }

    private void faceBow(Player player) {
        float yaw = pose(1).pilotYaw();
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setYBodyRot(yaw);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        if (Objects.equals(getFirstPassenger(), passenger)) {
            stop();
            lastPilotTick = -1;
            entityData.set(PILOT_LOOK, 0);
            keyLift = 0;
            braking = false;
            entityData.set(DIVING, false);
        }
        super.removePassenger(passenger);
        if (passenger instanceof ServerPlayer player && airborne && !player.isCreative()
                && level().isEmptyBlock(blockPosition().below(3))) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600));
        }
    }

    public void input(int lift, boolean braking, int look) {
        entityData.set(PILOT_LOOK, look);
        keyLift = lift;
        this.braking = braking;
    }

    private void stop() {
        motion.stop();
        entityData.set(BANK_TARGET, 0F);
    }

    private int quarterTurns() {
        return Math.floorMod(Math.round(getYRot() / 90), 4);
    }

    public boolean canDisassemble(ServerLevel level) {
        var aligned = hull.rotate(Rotation.values()[quarterTurns()]);
        return ChunkDisassembler.fits(level, TileAnchorPoint.landing(level, blockPosition(), aligned), aligned);
    }

    private boolean dock(ServerLevel level, boolean place) {
        stop();
        var aligned = hull.rotate(Rotation.values()[quarterTurns()]);
        var target = TileAnchorPoint.landing(level, blockPosition(), aligned);
        if (place) {
            if (!ChunkDisassembler.disassemble(level, target, aligned)) return false;
            for (var part : aligned.parts()) {
                if (part.state().getBlock() instanceof BlockAnchorPoint
                        && level.getBlockEntity(target.offset(part.offset())) instanceof TileAnchorPoint anchor) {
                    anchor.reconnect();
                }
            }
            return true;
        }
        if (!ChunkDisassembler.fits(level, target, aligned)) return false;
        setYRot(Math.round(getYRot() / 90) * 90);
        setPos(Vec3.atBottomCenterOf(target));
        return true;
    }

    private Component instruments(boolean detailed) {
        String compass = switch (Math.floorMod(quarterTurns() + heading / 90, 4)) {
            case 1 -> "E";
            case 2 -> "S";
            case 3 -> "W";
            default -> "N";
        };
        String info = compass + "   Y " + blockPosition().getY() + "   " + (airborne ? "Airship" : getSubmerge() ? "Submerged" : "Ship");
        if (detailed) info += "   " + hull.parts().size() + " blocks   " + fuel / 20 + "s fuel";
        return Component.literal(info);
    }

    public void control(ServerPlayer pilot, HelmActionMessage.Action action) {
        ServerLevel level = pilot.level();
        switch (action) {
            case INVENTORY -> ContainerVessel.open(pilot, this);
            case SUBMERGE -> {
                if (canSubmerge()) entityData.set(DIVING, !getSubmerge());
            }
            case ALIGN -> {
                if (!dock(level, false)) pilot.sendSystemMessage(Component.literal("Alignment obstructed"));
            }
            case DOCK -> {
                if (dock(level, true)) {
                    ejectPassengers();
                    discard();
                } else pilot.sendSystemMessage(Component.literal("Landing obstructed"));
            }
        }
    }

    public VesselPose pose(float partialTick) {
        return new VesselPose(getYRot(partialTick), heading, banking.angle(partialTick));
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return level().isClientSide() ? new VesselInterpolation(this) : InterpolationHandler.NO_OP;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return deck.accepts(passenger, getPassengers());
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return pose(1).rotate(deck.attachment(passenger, getPassengers()));
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        super.positionRider(passenger, move);
        if (!Objects.equals(passenger, getFirstPassenger()) || !(passenger instanceof Player pilot)) return;
        float turn = Mth.wrapDegrees(getYRot() - yRotO);
        if (pilot.isLocalPlayer() && lastPilotTick != pilot.tickCount) {
            lastPilotTick = pilot.tickCount;
            pilot.setYRot(pilot.getYRot() + turn);
            pilot.setYHeadRot(pilot.getYHeadRot() + turn);
        }
        pilot.setYBodyRot(pose(1).pilotYaw());
        pilot.yBodyRotO = pilot.yBodyRot - turn;
        if (level().isClientSide() && !pilot.isLocalPlayer()) {
            float previous = Mth.wrapDegrees(pilot.yHeadRotO - pilot.yBodyRotO);
            float look = Mth.rotLerp(.5F, previous, entityData.get(PILOT_LOOK));
            pilot.setYHeadRot(pilot.yBodyRot + look);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && getFirstPassenger() instanceof ServerPlayer pilot) {
            navigate(server, pilot);
        }
        banking.tick(entityData.get(BANK_TARGET));
    }

    private void navigate(ServerLevel server, ServerPlayer pilot) {
        var input = pilot.getLastClientInput();
        int drive = Boolean.compare(input.forward(), input.backward());
        int steering = Boolean.compare(input.right(), input.left());
        if (!pilot.mayBuild()) {
            stop();
            return;
        }
        if (braking) {
            drive = steering = 0;
            motion.blockTurn();
        }
        if (drive != 0 && fuel == 0 && tickCount % 20 == 0) fuel = engines.refuel(server);
        double turn = motion.steer(steering, fuel > 0);
        float yaw = getYRot() + (float) turn;
        if (Math.abs(turn) < .00001) turn = 0;
        if (turn != 0 && fits(server, position(), yaw)) {
            setYRot(yaw);
        } else {
            motion.blockTurn();
            turn = 0;
        }
        entityData.set(BANK_TARGET, turn == 0 ? 0F : steering * (fuel > 0 ? 6.25F : 5F));
        int climb = keyLift;
        if (!airborne) climb = buoyancy(server);
        motion.advance(turn, drive, braking && airborne ? 0 : climb, airborne, fuel > 0, braking);
        if (!airborne && !getSubmerge() && climb == 0) motion.settle(getY() - blockPosition().getY());
        if (fuel > 0 && drive != 0) fuel--;
        if ((gauge || extended) && tickCount % 10 == 0) pilot.sendOverlayMessage(instruments(extended));
        moveHull(server);
    }

    private int buoyancy(ServerLevel server) {
        var waterline = blockPosition().above(keel + draft);
        boolean supported = server.getFluidState(waterline.below()).is(FluidTags.WATER);
        if (getSubmerge() && supported) return keyLift;
        if (server.getFluidState(waterline).is(FluidTags.WATER)) return 1;
        if (!supported) return -1;
        return 0;
    }

    private void moveHull(ServerLevel server) {
        var horizontal = new Vec3(motion.sideways(), 0, -motion.forward())
                .yRot((float) Math.toRadians(-getYRot() - heading));
        if (horizontal.lengthSqr() > 0) {
            var next = position().add(horizontal);
            if (fits(server, next, getYRot())) setPos(next);
            else motion.blockHorizontal();
        }
        if (motion.vertical() != 0) {
            var next = position().add(0, motion.vertical(), 0);
            if (fits(server, next, getYRot())) setPos(next);
            else motion.blockVertical();
        }
    }

    private boolean fits(ServerLevel level, Vec3 center, float yaw) {
        double angle = Math.toRadians(yaw);
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        var pos = new BlockPos.MutableBlockPos();
        for (var part : hull.parts()) {
            var offset = part.offset();
            pos.set(center.x + offset.getX() * cos - offset.getZ() * sin,
                    center.y + offset.getY(), center.z + offset.getX() * sin + offset.getZ() * cos);
            if (!ChunkDisassembler.canOccupy(level, pos)) return false;
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (level() instanceof ServerLevel server) {
            if (player.isShiftKeyDown()) {
                if (isVehicle() || !dock(server, true)) return InteractionResult.FAIL;
                discard();
            } else player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PILOT_LOOK, 0);
        builder.define(DIVING, false);
        builder.define(BANK_TARGET, 0F);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        fuel = input.getIntOr("Fuel", 0);
        input.getInt("Turn").ifPresent(turn -> setYRot(turn * 90F));
        var bytes = input.read("chunk", Codec.BYTE_BUFFER).orElseThrow();
        var data = new byte[bytes.remaining()];
        bytes.get(data);
        var chunk = new CompressedChunkData(data).loadBlocks();
        var tiles = new HashMap<BlockPos, CompoundTag>();
        for (var entry : input.childrenListOrEmpty("tiles")) {
            var pos = entry.getIntArray("pos").orElseThrow();
            tiles.put(new BlockPos(pos[0], pos[1], pos[2]), entry.read("tile", CompoundTag.CODEC).orElseThrow());
        }
        setMobileChunk(new MobileChunk(chunk.parts().stream().map(block -> new LocatedBlock(
                block.offset(), block.state(), Optional.ofNullable(tiles.get(block.offset())))).toList()));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Fuel", fuel);
        output.store("chunk", Codec.BYTE_BUFFER, ByteBuffer.wrap(new CompressedChunkData(hull).getBytes()));
        var tiles = output.childrenList("tiles");
        for (var block : hull.parts()) {
            if (block.data().isEmpty()) continue;
            var entry = tiles.addChild();
            var pos = block.offset();
            entry.putIntArray("pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            entry.putInt("state", Block.getId(block.state()));
            entry.store("tile", CompoundTag.CODEC, block.data().get());
        }
    }

}
