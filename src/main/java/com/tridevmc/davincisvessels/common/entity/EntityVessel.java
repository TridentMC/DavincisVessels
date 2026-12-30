package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.client.control.VesselControllerClient;
import com.tridevmc.davincisvessels.client.gui.ContainerVessel;
import com.tridevmc.davincisvessels.common.IElementProvider;
import com.tridevmc.davincisvessels.common.VesselAdvancement;
import com.tridevmc.davincisvessels.common.api.tileentity.ITileEngineModifier;
import com.tridevmc.davincisvessels.common.control.EnumVesselControlType;
import com.tridevmc.davincisvessels.common.control.VesselControllerCommon;
import com.tridevmc.davincisvessels.common.tileentity.TileHelm;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkDisassembler;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.entity.MovingWorldCapabilities;
import com.tridevmc.movingworld.common.entity.MovingWorldHandlerCommon;
import com.tridevmc.movingworld.common.network.message.MovingWorldDataRequestMessage;
import com.tridevmc.movingworld.common.util.MathHelperMod;
import com.tridevmc.movingworld.common.util.Vec3dMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.ImmutablePair;

import java.util.Objects;
import java.util.stream.Stream;

public class EntityVessel extends EntityMovingWorld implements IElementProvider<ContainerVessel> {

    public static final EntityDataAccessor<Float> ENGINE_POWER = SynchedEntityData.defineId(EntityVessel.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<Boolean> CAN_MOVE = SynchedEntityData.defineId(EntityVessel.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Boolean> CAN_SUBMERGE = SynchedEntityData.defineId(EntityVessel.class, EntityDataSerializers.BOOLEAN);
    public static final EntityDataAccessor<Byte> IS_SUBMERGED = SynchedEntityData.defineId(EntityVessel.class, EntityDataSerializers.BYTE);

    public static final float BASE_FORWARD_SPEED = 0.005F, BASE_TURN_SPEED = 0.5F, BASE_LIFT_SPEED = 0.004F;
    public VesselCapabilities capabilities;
    private VesselControllerCommon controller;
    private MovingWorldHandlerCommon handler;
    private VesselAssemblyInteractor vesselAssemblyInteractor;
    private int driftCooldown = 0;
    private boolean submerge;

    public EntityVessel(Level world) {
        super(DavincisVesselsMod.CONTENT.entityVessel, world);
        capabilities = new VesselCapabilities(this, true);
    }

    @Override
    public void baseTick() {
        super.baseTick();

        if (!level().isClientSide()) {
            driftCooldown -= 1;
            boolean hasEngines = capabilities.getEngines() != null && capabilities.getEnginePower() > 0;
            getEntityData().set(CAN_MOVE, !DavincisVesselsMod.CONFIG.enginesMandatory || hasEngines);
        } else {
            submerge = getSubmerge();
        }
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(DavincisVesselsMod.CONTENT.blockHelm);
    }

    public boolean getSubmerge() {
        return getEntityData().get(IS_SUBMERGED) == (byte) 1;
    }

    public void setSubmerge(boolean submerge) {
        this.submerge = submerge;
        if (!level().isClientSide()) {
            getEntityData().set(IS_SUBMERGED, submerge ? (byte) 1 : (byte) 0);
            if (getMobileChunk().marker != null && getMobileChunk().marker.tile instanceof TileHelm helm) {
                helm.submerge = submerge;
            }
        }
    }

    @Override
    public MovingWorldHandlerCommon getHandler() {
        return handler;
    }

    @Override
    public void initMovingWorld(SynchedEntityData.Builder builder) {
        builder.define(ENGINE_POWER, 0F);
        builder.define(CAN_MOVE, false);
        builder.define(CAN_SUBMERGE, false);
        builder.define(IS_SUBMERGED, (byte) 0);
    }

    @Override
    public void initMovingWorldClient() {
        handler = new VesselHandlerClient(this);
        controller = new VesselControllerClient();
    }

    @Override
    public void initMovingWorldCommon() {
        handler = new VesselHandlerServer(this);
        controller = new VesselControllerCommon();
    }

    @Override
    public MovingWorldCapabilities getMovingWorldCapabilities() {
        return this.capabilities == null ? new VesselCapabilities(this, true) : this.capabilities;
    }

    @Override
    public void setCapabilities(MovingWorldCapabilities capabilities) {
        if (capabilities instanceof VesselCapabilities) {
            this.capabilities = (VesselCapabilities) capabilities;
        }
    }

    /**
     * Aligns to the closest anchor within the radius specified in the configuration.
     */
    public boolean alignToAnchor() {
        ImmutablePair<LocatedBlock, LocatedBlock> closestRelation = capabilities.findClosestValidAnchor(DavincisVesselsMod.CONFIG.anchorRadius);
        if (!closestRelation.getLeft().equals(LocatedBlock.AIR)
                && !closestRelation.getRight().equals(LocatedBlock.AIR)) {
            BlockPos chunkAnchor = closestRelation.getLeft().pos;
            BlockPos worldAnchor = closestRelation.getRight().pos;
            super.alignToGrid(true);

            float yaw = Math.round(getYRot() / 90F) * 90F;
            yaw = (float) Math.toRadians(yaw);
            float ox = -getMobileChunk().getCenterX();
            float oz = -getMobileChunk().getCenterZ();
            Vec3dMod vec = new Vec3dMod(chunkAnchor.getX() + ox, 0, chunkAnchor.getZ() + oz);
            vec = vec.rotateAroundY(yaw);

            BlockPos pos = new BlockPos(MathHelperMod.round_double(vec.x), 0, MathHelperMod.round_double(vec.z));
            setPos(worldAnchor.getX() + -pos.getX(), worldAnchor.getY() + 2, worldAnchor.getZ() + -pos.getZ());

            super.alignToGrid(false);
            updatePassengerPosition(getControllingPassenger(), riderDestination, 1);

            return true;
        }
        return false;
    }

    @Override
    public void alignToGrid(boolean doPosAdjustment) {
        if (!alignToAnchor())
            super.alignToGrid(true);
    }

    @Override
    public boolean isBraking() {
        return controller.getVesselControl() == 3;
    }

    @Override
    public MovingWorldAssemblyInteractor getNewAssemblyInteractor() {
        return new VesselAssemblyInteractor();
    }

    @Override
    public void writeMovingWorldNBT(CompoundTag tag) {
        tag.putBoolean("submerge", submerge);
    }

    @Override
    public void readMovingWorldNBT(CompoundTag tag) {
        setSubmerge(tag.getBooleanOr("submerge", false));
    }

    @Override
    public void writeMovingWorldSpawnData(ByteBuf data) {
    }

    @Override
    public void handleControl(double horizontalVelocity) {
        capabilities.updateEngines();

        if (getControllingPassenger() == null) {
            if (prevRiddenByEntity != null) {
                if (DavincisVesselsMod.CONFIG.disassembleOnDismount) {
                    alignToGrid(true);
                    updatePassengerPosition(prevRiddenByEntity, riderDestination, 1);
                    disassemble(false);
                } else {
                    if (!level().isClientSide() && isFlying()) {
                        driftCooldown = 20 * 6;
                        EntityParachute parachute = new EntityParachute(level(), this, riderDestination);
                        if (hasRoomBelow(parachute) && level().addFreshEntity(parachute)) {
                            prevRiddenByEntity.setShiftKeyDown(false);
                            prevRiddenByEntity.startRiding(parachute);
                        }
                    }
                }
                prevRiddenByEntity = null;
            }
        }

        if (getControllingPassenger() == null || !capabilities.canMove()) {
            if (isFlying()) {
                this.setDeltaMovement(this.getDeltaMovement().subtract(0, BASE_LIFT_SPEED * 0.2F, 0));
            }
        } else {
            handlePlayerControl();
            prevRiddenByEntity = getControllingPassenger();
        }
    }

    private boolean hasRoomBelow(EntityParachute parachute) {
        AABB start = parachute.getBoundingBox();
        AABB belowHull = start.move(0, getY() - 2 - start.minY, 0);
        return level().noBlockCollision(parachute, start.minmax(belowHull));
    }

    public BlockPos getPilotSeat() {
        return riderDestination.relative(frontDirection.getOpposite());
    }

    @Override
    public void updatePassengerPosition(Entity passenger, BlockPos riderDestination, int flags) {
        super.updatePassengerPosition(passenger, riderDestination, flags);

        if (submerge && !level().isClientSide()) {
            Entity rider = passenger instanceof EntitySeat ? passenger.getFirstPassenger() : passenger;
            if (rider instanceof LivingEntity livingPassenger) {
                addUnderwaterEffect(livingPassenger, MobEffects.WATER_BREATHING);
                addUnderwaterEffect(livingPassenger, MobEffects.NIGHT_VISION);
            }
        }
    }

    @Override
    protected Vec3 getPassengerPosition(Entity passenger, BlockPos riderDestination, int flags, float yaw) {
        var position = super.getPassengerPosition(passenger, riderDestination, flags, yaw);
        if (passenger != getControllingPassenger()) {
            return position;
        }
        var seated = DavincisVesselsMod.BLOCK_CONFIG.isSeat(getMobileChunk().getBlockState(getPilotSeat()).getBlock());
        return position.subtract(0, seated ? 0.3D : 0.63D, 0);
    }

    @Override
    protected Stream<AABB> getRiderBoxes(float yaw) {
        return Stream.concat(super.getRiderBoxes(yaw), capabilities.getSeats().stream()
                .filter(Entity::isVehicle)
                .map(seat -> seat.getFirstPassenger().getBoundingBox()
                        .move(getPassengerPosition(seat, seat.getChunkPos(), 0, yaw).subtract(seat.position()))));
    }

    private void addUnderwaterEffect(LivingEntity passenger, Holder<MobEffect> effect) {
        MobEffectInstance active = passenger.getEffect(effect);
        if (active == null || !active.isInfiniteDuration() && active.getDuration() <= 20 * 11)
            passenger.addEffect(new MobEffectInstance(effect, 20 * 12, 1));
    }

    public float getFrontYaw() {
        return frontDirection.toYRot() - getYRot();
    }

    @Override
    protected void applyYawToEntity(Entity entityToUpdate) {
        if (!level().isClientSide() || !(entityToUpdate instanceof Player player)) {
            return;
        }
        float turn = -Mth.wrapDegrees(getYRot() - yRotO);
        if (player.isLocalPlayer()) {
            player.setYRot(player.getYRot() + turn);
            player.setYHeadRot(player.getYHeadRot() + turn);
        }
        if (Objects.equals(player, getControllingPassenger())) {
            player.setYBodyRot(getFrontYaw());
            player.yBodyRotO = player.yBodyRot - turn;
        }
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (passenger instanceof ServerPlayer pilot) {
            VesselAdvancement.MOUNT.award(pilot);
        }
        if (level().isClientSide() && Objects.equals(passenger, getControllingPassenger())) {
            passenger.setYRot(getFrontYaw());
            passenger.setYHeadRot(getFrontYaw());
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        if (Objects.equals(passenger, getControllingPassenger())) {
            controller.releaseControl();
        }
        super.removePassenger(passenger);
    }

    @Override
    public void spawnParticles(double horvel) {
        if (capabilities.getEngines() != null && !capabilities.getEngines().isEmpty()) {
            float yaw = (float) Math.toRadians(getYRot());
            for (ITileEngineModifier engine : capabilities.getEngines()) {
                if (engine.getPowerIncrement(capabilities) != 0F) {
                    BlockPos pos = ((BlockEntity) engine).getBlockPos();
                    Vec3dMod vec = new Vec3dMod(pos.getX() - getMobileChunk().getCenterX() + 0.5f,
                            pos.getY() - getMobileChunk().minY(),
                            pos.getZ() - getMobileChunk().getCenterZ() + 0.5f);
                    vec = vec.rotateAroundY(yaw);
                    level().addParticle(ParticleTypes.LARGE_SMOKE,
                            getX() + vec.x, getY() + vec.y + 1d, getZ() + vec.z, 0d, 0d, 0d);
                }
            }
        }
    }

    public int getBelowWater() {
        byte b0 = 5;
        int blocksPerMeter = (int) (b0 * (getBoundingBox().maxY - getBoundingBox().minY));
        int belowWater = 0;
        for (; belowWater < blocksPerMeter; belowWater++) {
            double d1 = getBoundingBox().minY
                    + (getBoundingBox().maxY - getBoundingBox().minY) * belowWater / blocksPerMeter;
            double d2 = getBoundingBox().minY
                    + (getBoundingBox().maxY - getBoundingBox().minY) * (belowWater + 1) / blocksPerMeter;
            AABB axisalignedbb = new AABB(getBoundingBox().minX, d1, getBoundingBox().minZ, getBoundingBox().maxX, d2, getBoundingBox().maxZ);

            if (!isAABBInLiquidNotFall(level(), axisalignedbb)) {
                break;
            }
        }

        return belowWater;
    }

    @Override
    public void handleServerUpdate(double horizontalVelocity) {
        boolean submergeMode = getSubmerge();

        byte b0 = 5;
        float waterVolume = 0F;
        int belowWater = getBelowWater();
        if (belowWater > 0 && layeredBlockVolumeCount != null) {
            int k = belowWater / b0;
            for (int y = 0; y <= k && y < layeredBlockVolumeCount.length; y++) {
                if (y == k) {
                    waterVolume += layeredBlockVolumeCount[y] * (belowWater % b0) * 1F / b0;
                } else {
                    waterVolume += layeredBlockVolumeCount[y] * 1F;
                }
            }
        }

        if (onGround()) {
            setFlying(false);
        }

        float gravity = 0.05F;
        if (waterVolume > 0F && !submergeMode) {
            setFlying(false);
            float buoyancyforce = 1F * waterVolume * gravity; //F = rho * V * g (Archimedes' principle)
            float mass = getMovingWorldCapabilities().getMass();
            setDeltaMovement(getDeltaMovement().add(0, buoyancyforce / mass, 0));
        }

        if (DavincisVesselsMod.CONFIG.enableVesselDownfall) {
            if (!isFlying() || (submergeMode && belowWater <= (getMobileChunk().maxY() * 5 / 3 * 2)))
                setDeltaMovement(getDeltaMovement().subtract(0, gravity, 0));
        } else {
            if (!capabilities.canFly() && !capabilities.canSubmerge())
                setDeltaMovement(getDeltaMovement().subtract(0, gravity, 0));
        }

        var previousY = getY();
        super.handleServerUpdate(horizontalVelocity);
        if (getControllingPassenger() instanceof ServerPlayer pilot) {
            if (submergeMode && belowWater > 0) {
                VesselAdvancement.SUBMERSE.award(pilot);
            } else if (!submergeMode && belowWater == 0 && getY() > previousY && super.isFlying()) {
                VesselAdvancement.FLY.award(pilot);
            }
        }
    }

    @Override
    public void handleServerUpdatePreRotation() {
        if (DavincisVesselsMod.CONFIG.vesselControlType == EnumVesselControlType.VANILLA) {
            double newYaw = getYRot();
            double dx = xo - getX();
            double dz = zo - getZ();

            if (getControllingPassenger() != null && !isBraking() && dx * dx + dz * dz > 0.01D) {
                newYaw = 270F - Math.toDegrees(Math.atan2(dz, dx)) + frontDirection.get2DDataValue() * 90F;
            }

            double deltayaw = Mth.wrapDegrees(newYaw - getYRot());
            double maxyawspeed = 2D;
            if (deltayaw > maxyawspeed) {
                deltayaw = maxyawspeed;
            }
            if (deltayaw < -maxyawspeed) {
                deltayaw = -maxyawspeed;
            }

            var turnedYaw = (float) (getYRot() + deltayaw);
            if (canTurnTo(turnedYaw)) {
                setYRot(turnedYaw);
            }
        }
    }

    @Override
    public boolean disassemble(boolean overwrite) {
        if (level().isClientSide())
            return true;

        updatePassengerPosition(getControllingPassenger(), riderDestination, 1);

        ChunkDisassembler disassembler = getDisassembler();
        disassembler.overwrite = overwrite;

        if (!disassembler.canDisassemble(getNewAssemblyInteractor())) {
            if (prevRiddenByEntity instanceof Player player) {
                player.sendOverlayMessage(Component.literal("Cannot disassemble vessel here"));
            }
            return false;
        }

        AssembleResult result = disassembler.doDisassemble(getNewAssemblyInteractor());
        if (result.getMovingWorldMarker() != null) {
            BlockEntity te = result.getMovingWorldMarker().tile;
            if (te instanceof TileHelm) {
                ((TileHelm) te).setAssembleResult(result);
                ((TileHelm) te).setInfo(getInfo());
            }
        }

        return true;
    }

    private void handlePlayerControl() {
        if (getControllingPassenger() instanceof ServerPlayer pilot && ((VesselCapabilities) getMovingWorldCapabilities()).canMove()) {
            Input input = pilot.getLastClientInput();
            double throttle = Boolean.compare(input.forward(), input.backward());
            if (isFlying()) {
                throttle *= 0.5D;
            }

            if (DavincisVesselsMod.CONFIG.vesselControlType == EnumVesselControlType.DAVINCIS) {
                double steer = Boolean.compare(input.left(), input.right());
                motionYaw += steer * BASE_TURN_SPEED * capabilities.getRotationMult()
                        * DavincisVesselsMod.CONFIG.turnSpeed;

                float yaw = (float) Math.toRadians(180F - getYRot() + frontDirection.get2DDataValue() * 90F);
                Vec3dMod vec = new Vec3dMod(getDeltaMovement().x, 0D, getDeltaMovement().z);
                vec = vec.rotateAroundY(yaw);
                vec = vec.setX(vec.x * 0.9D);
                vec = vec.setZ(vec.z - throttle * BASE_FORWARD_SPEED * capabilities.getSpeedMult());
                vec = vec.rotateAroundY(-yaw);
                vec = vec.setY(getDeltaMovement().y);
                this.setDeltaMovement(vec);
            } else if (DavincisVesselsMod.CONFIG.vesselControlType == EnumVesselControlType.VANILLA) {
                if (throttle > 0.0D) {
                    double dsin = -Math.sin(Math.toRadians(pilot.getYRot()));
                    double dcos = Math.cos(Math.toRadians(pilot.getYRot()));

                    this.setDeltaMovement(this.getDeltaMovement().add(dsin * BASE_FORWARD_SPEED * capabilities.speedMultiplier, 0,
                            dcos * BASE_FORWARD_SPEED * capabilities.speedMultiplier));
                }
            }
        }

        if (controller.getVesselControl() != 0) {
            if (controller.getVesselControl() == 4) {
                alignToGrid(true);
            } else if (isBraking()) {
                float yMult = isFlying() ? capabilities.brakeMult : 1;
                this.setDeltaMovement(this.getDeltaMovement().multiply(capabilities.brakeMult, yMult, capabilities.brakeMult));
            } else if (controller.getVesselControl() < 3 && capabilities.canFly()) {
                int i;
                if (controller.getVesselControl() == 2) {
                    setFlying(true);
                    i = 1;
                } else {
                    i = -1;
                }
                this.setDeltaMovement(this.getDeltaMovement().add(0, i * BASE_LIFT_SPEED * capabilities.getLiftMult(), 0));
            }
        }
    }

    @Override
    public boolean isPushable() {
        return super.isPushable() && driftCooldown <= 0;
    }

    @Override
    public boolean isFlying() {
        return (capabilities.canFly() && (super.isFlying() || controller.getVesselControl() == 2)) || getSubmerge();
    }

    public boolean areSubmerged() {
        return getSubmerge() && getBelowWater() > 0;
    }

    @Override
    public void readMovingWorldSpawnData(ByteBuf data) {
        new MovingWorldDataRequestMessage(this).sendToServer();
    }

    @Override
    public float getXRenderScale() {
        return 1F;
    }

    @Override
    public float getYRenderScale() {
        return 1F;
    }

    @Override
    public float getZRenderScale() {
        return 1F;
    }

    @Override
    public MovingWorldAssemblyInteractor getAssemblyInteractor() {
        if (vesselAssemblyInteractor == null)
            vesselAssemblyInteractor = (VesselAssemblyInteractor) getNewAssemblyInteractor();

        return vesselAssemblyInteractor;
    }

    @Override
    public void setAssemblyInteractor(MovingWorldAssemblyInteractor interactor) {
        //vesselAssemblyInteractor = (VesselAssemblyInteractor) interactor;
        //interactor.transferToCapabilities(getMovingWorldCapabilities());
    }

    public VesselControllerCommon getController() {
        return controller;
    }

    public boolean canSubmerge() {
        return entityData.get(CAN_SUBMERGE);
    }

    @Override
    public AbstractContainerMenu createMenu(int window, Inventory playerInventory, Player playerIn) {
        return new ContainerVessel(window, this, playerIn);
    }
}
