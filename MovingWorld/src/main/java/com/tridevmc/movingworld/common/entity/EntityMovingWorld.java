package com.tridevmc.movingworld.common.entity;

import com.google.common.collect.Lists;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.api.IMovingTile;
import com.tridevmc.movingworld.common.chunk.CompressedChunkData;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.MovingWorldAssemblyInteractor;
import com.tridevmc.movingworld.common.chunk.assembly.AssembleResult;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkDisassembler;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkServer;
import com.tridevmc.movingworld.common.entity.collision.OrientedBoundingBox;
import com.tridevmc.movingworld.common.util.AABBRotator;
import com.tridevmc.movingworld.common.util.MathHelperMod;
import com.tridevmc.movingworld.common.util.Vec3dMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.annotation.Nonnull;

/**
 * All moving sections of blocks extend from this class.
 */
public abstract class EntityMovingWorld extends Entity implements IEntityWithComplexSpawn {

    public static final EntityDataAccessor<Boolean> IS_FLYING = SynchedEntityData
            .defineId(EntityMovingWorld.class, EntityDataSerializers.BOOLEAN);
    public Player controllingPassenger;

    public float motionYaw;
    public Direction frontDirection;
    public BlockPos riderDestination;
    public Entity prevRiddenByEntity;
    public boolean disassembling = false;
    protected float groundFriction, horFriction, vertFriction;
    protected int[] layeredBlockVolumeCount;

    private EntityDimensions size = EntityDimensions.scalable(1, 1);
    private MovingWorldLayer[] layers = {};
    private int disassembleTimer = 100;
    private MobileChunk mobileChunk;
    private MovingWorldInfo info;
    private ChunkDisassembler disassembler;

    public EntityMovingWorld(EntityType<? extends EntityMovingWorld> type, Level world) {
        super(type, world);
        this.info = new MovingWorldInfo();
        if (world.isClientSide()) {
            this.initClient();
        } else {
            this.initCommon();
        }

        this.motionYaw = 0F;
        this.setRequiresPrecisePosition(true);

        this.layeredBlockVolumeCount = null;
        this.frontDirection = Direction.NORTH;

        this.groundFriction = 0.9F;
        this.horFriction = 0.994F;
        this.vertFriction = 0.95F;

        this.prevRiddenByEntity = null;
    }

    public static boolean isAABBInLiquidNotFall(Level world, AABB aabb) {
        int i = Mth.floor(aabb.minX);
        int j = Mth.floor(aabb.maxX + 1D);
        int k = Mth.floor(aabb.minY);
        int l = Mth.floor(aabb.maxY + 1D);
        int i1 = Mth.floor(aabb.minZ);
        int j1 = Mth.floor(aabb.maxZ + 1D);

        for (int x = i; x < j; ++x) {
            for (int y = k; y < l; ++y) {
                for (int z = i1; z < j1; ++z) {
                    BlockState blockState = world.getBlockState(new BlockPos(x, y, z));

                    if (!blockState.getFluidState().isEmpty()
                            && blockState.getBlock() instanceof LiquidBlock) {
                        int j2 = blockState.getValue(LiquidBlock.LEVEL);
                        double d0;

                        if (j2 < 8) {
                            d0 = y + 1 - j2 / 8.0D;

                            if (d0 >= aabb.minY) {
                                return true;
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.controllingPassenger == null;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    public abstract MovingWorldHandlerCommon getHandler();

    public int[] getLayeredBlockVolumeCount() {
        return this.layeredBlockVolumeCount;
    }

    public void setLayeredBlockVolumeCount(int[] layeredBlockVolumeCount) {
        this.layeredBlockVolumeCount = layeredBlockVolumeCount;
    }

    private void initClient() {
        this.mobileChunk = new MobileChunkClient(this.level(), this);
        this.initMovingWorldClient();
    }

    private void initCommon() {
        this.mobileChunk = new MobileChunkServer(this.level(), this);
        this.initMovingWorldCommon();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(IS_FLYING, false);
        this.initMovingWorld(builder);
    }

    public abstract void initMovingWorld(SynchedEntityData.Builder builder);

    public abstract void initMovingWorldClient();

    public abstract void initMovingWorldCommon();

    @Nonnull
    public MobileChunk getMobileChunk() {
        return this.mobileChunk;
    }

    /**
     * Called before returning the entity from AssembleResult.getEntity
     *
     * @see AssembleResult
     */
    public void assembleResultEntity() {
    }

    public abstract MovingWorldCapabilities getMovingWorldCapabilities();

    public abstract void setCapabilities(MovingWorldCapabilities capabilities);

    public ChunkDisassembler getDisassembler() {
        if (this.disassembler == null) {
            this.disassembler = new ChunkDisassembler(this);
        }
        return this.disassembler;
    }

    public MovingWorldInfo getInfo() {
        return this.info;
    }

    public void setInfo(MovingWorldInfo movingWorldInfo) {
        if (movingWorldInfo == null) {
            throw new NullPointerException("Cannot set null moving world info");
        }
        this.info = movingWorldInfo;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 vec) {
        return this.getHandler().interact(player, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        this.mobileChunk.onChunkUnload();
        this.getMovingWorldCapabilities().clear();
    }

    @Override
    public void baseTick() {
        super.baseTick();
        if (this.mobileChunk.isModified) {
            this.mobileChunk.isModified = false;
            this.getHandler().onChunkUpdate();
        }
    }

    public void updateBoundingBox() {
        this.setBoundingBox(this.makeBoundingBox(this.position()));
        for (MovingWorldLayer layer : this.layers) {
            layer.updateBoundingBox();
        }
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        if (this.mobileChunk == null) {
            return super.makeBoundingBox(position);
        }
        AABB bb = this.makeHullBox(position);
        return AABBRotator.rotateAABBAroundY(bb, position.x, position.z, (float) Math.toRadians(this.getYRot()));
    }

    private AABB makeHullBox(Vec3 position) {
        return new AABB(position.x - this.mobileChunk.getCenterX(), position.y, position.z - this.mobileChunk.getCenterZ(),
                position.x + this.mobileChunk.getCenterX(), position.y + this.getBbHeight(), position.z + this.mobileChunk.getCenterZ());
    }

    public void setSize(float w, float h) {
        if (w != this.size.width() || h != this.size.height()) {
            this.size = EntityDimensions.scalable(w, h);
            this.refreshDimensions();
        }
    }

    @Override
    public boolean fudgePositionAfterSizeChange(EntityDimensions previousDimensions) {
        return false;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size == null ? super.getDimensions(pose) : this.size;
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        this.updateBoundingBox();
        if (noPhysics) {
            super.move(type, movement);
            return;
        }

        if (type == MoverType.PISTON) {
            movement = this.limitPistonMovement(movement);
            if (movement.equals(Vec3.ZERO)) {
                return;
            }
        }

        if (this.stuckSpeedMultiplier.lengthSqr() > 1.0E-7D) {
            movement = movement.multiply(this.stuckSpeedMultiplier);
            this.stuckSpeedMultiplier = Vec3.ZERO;
            this.setDeltaMovement(Vec3.ZERO);
        }

        List<OrientedBoundingBox> boxes = this.getCollisionBoxes(this.getYRot());
        Vec3 allowedMovement = OrientedBoundingBox.clampMovement(boxes, this.getPotentialCollisions(boxes, movement), movement);

        if (allowedMovement.lengthSqr() > 1.0E-7D) {
            this.setPos(this.getX() + allowedMovement.x, this.getY() + allowedMovement.y, this.getZ() + allowedMovement.z);
            this.updateBoundingBox();
        }

        this.horizontalCollision = !Mth.equal(movement.x, allowedMovement.x) || !Mth.equal(movement.z, allowedMovement.z);
        this.verticalCollision = !Mth.equal(movement.y, allowedMovement.y);
        this.setOnGround(this.verticalCollision && movement.y < 0.0D);

        // Clamp motion.
        Vec3 motion = this.getDeltaMovement();
        this.setDeltaMovement(allowedMovement.x == movement.x ? motion.x : 0,
                allowedMovement.y == movement.y ? motion.y : 0,
                allowedMovement.z == movement.z ? motion.z : 0);
    }

    private List<AABB> getPotentialCollisions(List<OrientedBoundingBox> collisionBoxes, Vec3 move) {
        List<AABB> boxes = Lists.newArrayList();
        for (OrientedBoundingBox collisionBox : collisionBoxes) {
            this.level().getBlockCollisions(this, collisionBox.getSweptBounds(move)).forEach(v -> boxes.addAll(v.toAabbs()));
        }
        return boxes;
    }

    /**
     * The hull followed by everyone riding it, as they would be placed at the given yaw.
     */
    private List<OrientedBoundingBox> getCollisionBoxes(float yaw) {
        AABB hull = this.getRealBoundingBox().getBb();
        List<OrientedBoundingBox> boxes = Lists.newArrayList(new OrientedBoundingBox(hull, 0, yaw, 0));
        // Legs that hang below the hull would catch on the ground.
        this.getRiderBoxes(yaw).forEach(box -> boxes.add(new OrientedBoundingBox(
                box.setMinY(Math.max(box.minY, hull.minY)).deflate(1D / 50D))));
        return boxes;
    }

    protected Stream<AABB> getRiderBoxes(float yaw) {
        return this.getPassengers().stream().map(passenger -> passenger.getBoundingBox()
                .move(this.getPassengerPosition(passenger, this.riderDestination, 1, yaw).subtract(passenger.position())));
    }

    protected boolean canTurnTo(float yaw) {
        List<OrientedBoundingBox> current = this.getCollisionBoxes(this.getYRot());
        List<OrientedBoundingBox> turned = this.getCollisionBoxes(yaw);
        List<AABB> obstacles = this.getPotentialCollisions(turned, Vec3.ZERO);
        return IntStream.range(0, turned.size())
                .noneMatch(i -> turned.get(i).hasNewCollision(obstacles, current.get(i)));
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public MovingWorldLayer[] getParts() {
        if (this.layers.length == 0) {
            this.updateLayers();
        }
        return this.layers;
    }

    private void updateLayers() {
        this.layers = IntStream.range(this.mobileChunk.minY(), this.mobileChunk.maxY())
                .mapToObj(this.mobileChunk::getLayerBounds)
                .filter(Objects::nonNull)
                .map(bounds -> bounds.move(-this.mobileChunk.getCenterX(), -this.mobileChunk.minY(), -this.mobileChunk.getCenterZ()))
                .map(bounds -> new MovingWorldLayer(this, bounds))
                .toArray(MovingWorldLayer[]::new);
    }

    @Override
    public void push(Entity entity) {
        if (entity instanceof EntityMovingWorld) {
            super.push(entity);
        }
    }

    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return this.level().isClientSide() ? new MovingWorldInterpolation(this) : InterpolationHandler.NO_OP;
    }

    public OrientedBoundingBox getRealBoundingBox() {
        return new OrientedBoundingBox(this.makeHullBox(this.position()).deflate(1D / 50D), 0, this.getYRot(), 0);
    }

    public boolean posChanged() {
        return this.getX() != this.xo || this.getY() != this.yo || this.getZ() != this.zo;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide()) {
            this.setSharedFlag(FLAG_GLOWING, this.isCurrentlyGlowing());
        }

        this.baseTick();

        double horVel = Math.sqrt(this.getDeltaMovement().x * this.getDeltaMovement().x + this.getDeltaMovement().z * this.getDeltaMovement().z);
        if (this.level().isClientSide()) {
            this.spawnParticles(horVel);
        }

        if (this.level().isClientSide()) {
            this.handleClientUpdate();
        } else {
            this.handleServerUpdate(horVel);
        }

        if (this.disassembling) {
            if (this.disassembleTimer <= 0) {
                this.disassembling = false;
                this.disassembleTimer = 100;
            } else {
                this.disassembleTimer--;
            }
        }
    }

    protected void handleClientUpdate() {
        this.updateTiles();
        this.updateBoundingBox();
    }

    private void updateTiles() {
        if (!this.getMobileChunk().movingWorldTileEntities.isEmpty()) {
            for (IMovingTile movingWorldTileEntity : Lists.newArrayList(this.getMobileChunk().movingWorldTileEntities)) {
                movingWorldTileEntity.tick(this.getMobileChunk());
            }
        }
        if (!this.getMobileChunk().updatableTiles.isEmpty()) {
            for (BlockEntity tickable : Lists.newArrayList(this.getMobileChunk().updatableTiles)) {
                this.tickTile(tickable);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends BlockEntity> void tickTile(T tile) {
        BlockEntityTicker<T> ticker = tile.getBlockState().getTicker(this.mobileChunk.getFakeWorld(), (BlockEntityType<T>) tile.getType());
        if (ticker != null) {
            ticker.tick(this.mobileChunk.getFakeWorld(), tile.getBlockPos(), tile.getBlockState(), tile);
        }
    }

    protected void handleServerUpdate(double horvel) {
        this.updateTiles();

        //START outer forces
        float gravity = 0.05F;
        if (!this.isFlying()) {
            this.setDeltaMovement(this.getDeltaMovement().subtract(0, gravity, 0));
        }
        //END outer forces

        this.handleControl(horvel);

        //START limit motion
        double newHorVel = Math.sqrt(this.getDeltaMovement().x * this.getDeltaMovement().x + this.getDeltaMovement().z * this.getDeltaMovement().z);
        double maxVel = this.getMovingWorldCapabilities().getSpeedLimit();
        if (newHorVel > maxVel) {
            double d = maxVel / newHorVel;
            this.setDeltaMovement(this.getDeltaMovement().multiply(d, 1, d));
            newHorVel = maxVel;
        }
        this.setDeltaMovement(new Vec3(this.getDeltaMovement().x, MathHelperMod.clamp_double(this.getDeltaMovement().y, -maxVel, maxVel), this.getDeltaMovement().z));
        //END limit motion

        if (this.onGround()) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(this.groundFriction, this.groundFriction, this.groundFriction));
        }
        this.handleRotation();
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setPos(this.getX(), Math.min(this.getY(), this.level().getMaxY()), this.getZ());
        this.setDeltaMovement(this.getDeltaMovement().multiply(this.horFriction, this.vertFriction, this.horFriction));

        this.handleServerUpdatePreRotation();
        this.setRot(this.getYRot(), this.getXRot());
        this.handleCollision(this.getX(), this.getY(), this.getZ());
    }

    public void handleServerUpdatePreRotation() {
    }

    private void handleRotation() {
        if (motionYaw == 0) {
            return;
        }
        //TODO: Convert to non aligned bounding boxes.

        float newRotationPitch = this.getXRot()
                + (this.motionYaw * this.getMovingWorldCapabilities().getBankingMultiplier() - this.getXRot()) * 0.15f;
        float newMotionYaw = motionYaw * 0.7F;
        float newRotationYaw = newMotionYaw + this.getYRot();
        if (!this.canTurnTo(newRotationYaw)) {
            this.motionYaw = 0;
            return;
        }

        this.setXRot(newRotationPitch);
        this.motionYaw = newMotionYaw;
        this.setYRot(newRotationYaw);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        this.updatePassengerPosition(passenger, this.riderDestination, 1);
    }

    public void updatePassengerPosition(Entity passenger, BlockPos riderDestination, int flags) {
        if (passenger != null && riderDestination != null && !this.disassembling) {
            passenger.setPos(this.getPassengerPosition(passenger, riderDestination, flags, this.getYRot()));
            this.applyYawToEntity(passenger);
        }
    }

    protected Vec3 getPassengerPosition(Entity passenger, BlockPos riderDestination, int flags, float yaw) {
        int frontDir = this.frontDirection.get2DDataValue();

        float yawRadians = (float) Math.toRadians(yaw);
        float pitch = (float) Math.toRadians(this.getXRot());

        int x1 = riderDestination.getX(), y1 = riderDestination.getY(), z1 = riderDestination.getZ();
        if ((flags & 1) == 1) {
            if (frontDir == 0) {
                z1 -= 1;
            } else if (frontDir == 1) {
                x1 += 1;
            } else if (frontDir == 2) {
                z1 += 1;
            } else if (frontDir == 3) {
                x1 -= 1;
            }

            BlockPos blockPos = new BlockPos(x1, Mth.floor(y1 + this.getMountedYOffset() + this.getYOffset(passenger)),
                    z1);
            BlockState state = this.mobileChunk.getBlockState(blockPos);
            if (state.isSolidRender()) {
                x1 = riderDestination.getX();
                y1 = riderDestination.getY();
                z1 = riderDestination.getZ();
            }
        }

        double yOff = (flags & 2) == 2 ? 0d : this.getMountedYOffset();
        Vec3dMod vec = new Vec3dMod(x1 - this.mobileChunk.getCenterX() + 0.5d,
                y1 - this.mobileChunk.minY() + yOff, z1 - this.mobileChunk.getCenterZ() + 0.5d);
        switch (frontDir) {
            case 0:
                vec = vec.rotateAroundZ(-pitch);
                break;
            case 1:
                vec = vec.rotateAroundX(pitch);
                break;
            case 2:
                vec = vec.rotateAroundZ(pitch);
                break;
            case 3:
                vec = vec.rotateAroundX(-pitch);
                break;
        }
        vec = vec.rotateAroundY(yawRadians);

        if ((flags & 1) == 1) {
            vec.add(0, 0.25, 0);
        }

        return new Vec3(this.getX() + vec.x, this.getY() + vec.y + this.getYOffset(passenger), this.getZ() + vec.z);
    }

    private double getYOffset(Entity passenger) {
        return passenger instanceof Player ? -0.35D : 0D;
    }

    protected void applyYawToEntity(Entity entityToUpdate) {
    }

    @Nullable
    @Override
    public Player getControllingPassenger() {
        return this.controllingPassenger;
    }

    @Override
    protected boolean isLocalClientAuthoritative() {
        return false;
    }

    @Override
    public boolean isClientAuthoritative() {
        return false;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger.equals(this.controllingPassenger)) {
            this.controllingPassenger = null;
        }
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (this.controllingPassenger == null && passenger instanceof Player) {
            this.controllingPassenger = (Player) passenger;
        }
    }

    private boolean handleCollision(double cPosX, double cPosY, double cPosZ) {
        boolean didCollide = false;
        if (!this.level().isClientSide()) {
            List<Entity> list = this.level().getEntities(this,
                    this.getBoundingBox().inflate(0.2D, 0.0D, 0.2D));
            if (list != null && !list.isEmpty()) {
                didCollide = true;
                for (Entity entity : list) {
                    if (!Objects.equals(entity, this.getControllingPassenger()) && entity.isPushable()) {
                        if (entity instanceof EntityMovingWorld) {
                            entity.push(this);
                        } else if (entity instanceof AbstractBoat) {
                            double d0 = cPosX - entity.getX();
                            double d1 = cPosZ - entity.getZ();
                            double d2 = Mth.absMax(d0, d1);

                            if (d2 >= 0.01D) {
                                d2 = Math.sqrt(d2);
                                d0 /= d2;
                                d1 /= d2;
                                double d3 = 1.0D / d2;

                                if (d3 > 1.0D) {
                                    d3 = 1.0D;
                                }

                                d0 *= d3;
                                d1 *= d3;
                                d0 *= 0.05D;
                                d1 *= 0.05D;
                                entity.push(-d0, 0.0D, -d1);
                            }
                        }
                    }
                }
            }

            for (int l = 0; l < 4; ++l) {
                int i1 = Mth.floor(cPosX + ((l % 2) - 0.5D) * 0.8D);
                int j1 = Mth.floor(cPosZ + ((((double) l) / 2) - 0.5D) * 0.8D);

                for (int k1 = 0; k1 < 2; ++k1) {
                    int l1 = Mth.floor(cPosY) + k1;
                    BlockState blockState = this.level().getBlockState(new BlockPos(i1, l1, j1));
                    Block block = blockState.getBlock();

                    if (block == Blocks.SNOW) {
                        this.level().destroyBlock(new BlockPos(i1, l1, j1), false);
                        this.horizontalCollision = false;
                    } else if (block == Blocks.LILY_PAD) {
                        this.level().destroyBlock(new BlockPos(i1, l1, j1), true);
                        this.horizontalCollision = false;
                    } else if (!blockState.isAir()) {
                        didCollide = true;
                    }
                }

            }
        }
        return didCollide;
    }

    @Override
    protected boolean updateFluidInteraction() {
        return false;
    }

    public boolean isFlying() {
        return this.getMovingWorldCapabilities().canFly() && this.entityData.get(IS_FLYING);
    }

    public void setFlying(boolean isFlying) {
        this.entityData.set(IS_FLYING, isFlying);
    }

    public abstract boolean isBraking();

    /**
     * Determines whether the entity should be pushed by fluids
     */
    @Override
    public boolean isPushedByFluid() {
        return this.tickCount > 60;
    }

    @Override
    public boolean shouldRiderSit() {
        return true;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double y = passenger.getY();
        for (MovingWorldLayer layer : this.getParts()) {
            AABB box = passenger.getDimensions(Pose.STANDING).makeBoundingBox(passenger.getX(), y, passenger.getZ());
            if (layer.getBoundingBox().intersects(box)) {
                y = layer.getBoundingBox().maxY;
            }
        }
        return new Vec3(passenger.getX(), y, passenger.getZ());
    }

    public double getMountedYOffset() {
        return 0.5D;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean isPushable() {
        return !this.isRemoved() && this.getControllingPassenger() == null;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGroundIn, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(double distance, float damageMultiplier, DamageSource source) {
        return false;
    }

    public float getHorizontalVelocity() {
        return (float) Math.sqrt(this.getDeltaMovement().x * this.getDeltaMovement().x + this.getDeltaMovement().z * this.getDeltaMovement().z);
    }

    public void alignToGrid(boolean doPosAdjustment) {
        this.setYRot(Math.round(this.getYRot() / 90F) * 90F);
        this.setXRot(0F);

        Vec3 vec = new Vec3(-this.mobileChunk.getCenterX(), -this.mobileChunk.minY(),
                -this.mobileChunk.getCenterZ());
        vec = vec.yRot((float) Math.toRadians(this.getYRot()));

        int ix = MathHelperMod.round_double(vec.x + this.getX());
        int iy = MathHelperMod.round_double(vec.y + this.getY());
        int iz = MathHelperMod.round_double(vec.z + this.getZ());

        if (doPosAdjustment) {
            this.setDeltaMovement(new Vec3(0, 0, 0));
            this.setPos(ix - vec.x, iy - vec.y, iz - vec.z);
        }

        this.setDeltaMovement(new Vec3(0, 0, 0));
    }

    public boolean disassemble(boolean overwrite) {
        if (this.level().isClientSide()) {
            return true;
        }

        this.updatePassengerPosition(this.getControllingPassenger(), this.riderDestination, 1);

        ChunkDisassembler disassembler = this.getDisassembler();
        disassembler.overwrite = overwrite;

        if (!disassembler.canDisassemble(this.getAssemblyInteractor())) {
            return false;
        }

        AssembleResult result = disassembler.doDisassemble(this.getNewAssemblyInteractor());

        return true;
    }

    public abstract MovingWorldAssemblyInteractor getNewAssemblyInteractor();

    public void dropAsItems() {
        BlockEntity tile;
        BlockState state;
        for (int i = this.mobileChunk.minX(); i < this.mobileChunk.maxX(); i++) {
            for (int j = this.mobileChunk.minY(); j < this.mobileChunk.maxY(); j++) {
                for (int k = this.mobileChunk.minZ(); k < this.mobileChunk.maxZ(); k++) {
                    tile = this.mobileChunk.getBlockEntity(new BlockPos(i, j, k));
                    if (tile instanceof Container) {
                        Container inv = (Container) tile;
                        for (int it = 0; it < inv.getContainerSize(); it++) {
                            ItemStack is = inv.getItem(it);
                            if (!is.isEmpty() && this.level() instanceof ServerLevel serverLevel) {
                                this.spawnAtLocation(serverLevel, is);
                            }
                        }
                    }
                    state = this.mobileChunk.getBlockState(new BlockPos(i, j, k));

                    if (state.getBlock() != Blocks.AIR) {
                        Block.dropResources(state, this.level(), new BlockPos(Mth.floor(this.getX()),
                                Mth.floor(this.getY()),
                                Mth.floor(this.getZ())));
                    }
                }
            }
        }
        this.discard();
    }

    protected void fillAirBlocks(BlockPos start) {
        Set<BlockPos> set = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        while (!open.isEmpty()) {
            BlockPos pos = open.remove();
            if (pos.getX() < this.mobileChunk.minX() - 1 || pos.getX() > this.mobileChunk.maxX()
                    || pos.getY() < this.mobileChunk.minY() - 1 || pos.getY() > this.mobileChunk.maxY()
                    || pos.getZ() < this.mobileChunk.minZ() - 1 || pos.getZ() > this.mobileChunk.maxZ()) {
                continue;
            }

            if (set.add(pos) && this.mobileChunk.removeBlock(pos, true)) {
                open.add(pos.offset(0, 1, 0));
                open.add(pos.offset(-1, 0, 0));
                open.add(pos.offset(0, 0, -1));
                open.add(pos.offset(1, 0, 0));
                open.add(pos.offset(0, 0, 1));
            }
        }
        this.mobileChunk.setOutsideBlocks(set);
    }

    public void setRiderDestination(Direction frontDirection, BlockPos riderDestination) {
        this.frontDirection = frontDirection;
        this.riderDestination = riderDestination;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        CompoundTag tag = new CompoundTag();
        CompressedChunkData compressedChunkData = new CompressedChunkData(this.mobileChunk, true);
        tag.putByteArray("chunk", compressedChunkData.getBytes());
        tag.putInt("riderDestinationX", this.riderDestination.getX());
        tag.putInt("riderDestinationY", this.riderDestination.getY());
        tag.putInt("riderDestinationZ", this.riderDestination.getZ());
        tag.putInt("front", this.frontDirection.get2DDataValue());

        if (!this.mobileChunk.chunkTileEntityMap.isEmpty()) {
            ListTag tileEntities = new ListTag();
            for (Map.Entry<BlockPos, BlockEntity> tile : this.mobileChunk.chunkTileEntityMap.entrySet()) {
                CompoundTag comp = new CompoundTag();
                int[] posArray = new int[]{tile.getKey().getX(), tile.getKey().getY(), tile.getKey().getZ()};
                comp.putIntArray("pos", posArray);
                comp.putInt("state", Block.getId(this.mobileChunk.getBlockState(tile.getKey())));
                comp.put("tile", tile.getValue().saveWithFullMetadata(this.registryAccess()));
                tileEntities.add(comp);
            }
            tag.put("tiles", tileEntities);
        }

        if (this.mobileChunk.marker != null) {
            CompoundTag markerComp = new CompoundTag();
            markerComp.putInt("markerPosX", this.mobileChunk.marker.pos.getX());
            markerComp.putInt("markerPosY", this.mobileChunk.marker.pos.getY());
            markerComp.putInt("markerPosZ", this.mobileChunk.marker.pos.getZ());
            tag.put("markerInfo", markerComp);
        }

        tag.putString("name", this.info.getName());
        if (this.info.getOwner() != null) {
            tag.putString("owner", this.info.getOwner().toString());
        }

        this.writeMovingWorldNBT(tag);
        output.store("movingWorld", CompoundTag.CODEC, tag);
    }

    public abstract void writeMovingWorldNBT(CompoundTag tag);

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        CompoundTag tag = input.read("movingWorld", CompoundTag.CODEC).orElseThrow();
        if (this.mobileChunk == null) {
            if (this.level() != null) {
                if (this.level().isClientSide()) {
                    this.initClient();
                } else {
                    this.initCommon();
                }
            }
        }

        new CompressedChunkData(tag.getByteArray("chunk").orElseThrow()).loadBlocks(this.mobileChunk);
        if (tag.contains("riderDestination")) {
            short s = tag.getShortOr("riderDestination", (short) 0);
            int rX = s & 0xF;
            int rY = s >>> 4 & 0xF;
            int rZ = s >>> 8 & 0xF;
            this.riderDestination = new BlockPos(rX, rY, rZ);
            this.frontDirection = Direction.NORTH;
        } else {
            int rX = tag.getIntOr("riderDestinationX", 0);
            int rY = tag.getIntOr("riderDestinationY", 0);
            int rZ = tag.getIntOr("riderDestinationZ", 0);
            this.riderDestination = new BlockPos(rX, rY, rZ);
            this.frontDirection = Direction.from2DDataValue(tag.getIntOr("front", 0));
        }

        ListTag tiles = tag.getListOrEmpty("tiles");
        for (int i = 0; i < tiles.size(); i++) {
            try {
                CompoundTag comp = tiles.getCompoundOrEmpty(i);
                int[] posArray = comp.getIntArray("pos").orElseThrow();
                BlockPos pos = new BlockPos(posArray[0], posArray[1], posArray[2]);
                BlockState state = Block.stateById(comp.getIntOr("state", 0));
                BlockEntity tile = BlockEntity.loadStatic(pos, state, comp.getCompoundOrEmpty("tile"), this.registryAccess());
                this.mobileChunk.setBlockEntity(pos, tile);
            } catch (Exception e) {
                MovingWorldMod.LOG.error("Failed to load a tile aboard a moving world", e);
            }
        }

        if (tag.contains("markerInfo")) {
            CompoundTag markerComp = (CompoundTag) tag.get("markerInfo");
            BlockPos markerPos = new BlockPos(markerComp.getIntOr("markerPosX", 0),
                    markerComp.getIntOr("markerPosY", 0),
                    markerComp.getIntOr("markerPosZ", 0));

            this.mobileChunk.marker = new LocatedBlock(this.mobileChunk.getBlockState(markerPos),
                    this.mobileChunk.getBlockEntity(markerPos), markerPos);
        }

        this.info = new MovingWorldInfo();
        this.info.setName(tag.getStringOr("name", ""));
        if (tag.contains("owner")) {
            this.info.setOwner(UUID.fromString(tag.getStringOr("owner", "")));
        }
        this.readMovingWorldNBT(tag);
    }

    public abstract void readMovingWorldNBT(CompoundTag tag);

    public void spawnParticles(double horvel) {
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf data) {
        data.writeInt(this.riderDestination.getX());
        data.writeInt(this.riderDestination.getY());
        data.writeInt(this.riderDestination.getZ());
        data.writeInt(this.frontDirection.get2DDataValue());

        data.writeUtf(this.info.getName());

        CompressedChunkData compressedChunkData = new CompressedChunkData(this.mobileChunk, true);
        compressedChunkData.writeTo(data);

        data.writeVarIntArray(Arrays.stream(this.getParts()).mapToInt(Entity::getId).toArray());
        this.writeMovingWorldSpawnData(data);
    }

    /**
     * Same as the code from the Entity Class but it doesn't spawn particles, as with larger moving worlds
     * it can cause a lot of lag.
     */
    @Override
    protected void doWaterSplashEffect() {
        float sqrtMotion = Mth.sqrt((float) (
                this.getDeltaMovement().x * this.getDeltaMovement().x * 0.20000000298023224D + this.getDeltaMovement().y * this.getDeltaMovement().y
                        + this.getDeltaMovement().z * this.getDeltaMovement().z * 0.20000000298023224D)) * 0.2F;
        sqrtMotion = sqrtMotion > 1.0F ? 1.0F : sqrtMotion;
        this.playSound(this.getSwimSplashSound(), sqrtMotion,
                1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
    }

    public abstract void writeMovingWorldSpawnData(ByteBuf data);

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf data) {
        int rX = data.readInt();
        int rY = data.readInt();
        int rZ = data.readInt();
        this.riderDestination = new BlockPos(rX, rY, rZ);
        this.frontDirection = Direction.from2DDataValue(data.readInt());

        this.info.setName(data.readUtf(32767));

        CompressedChunkData chunkData = new CompressedChunkData(data);
        chunkData.loadBlocks(this.mobileChunk);

        int[] layerIds = data.readVarIntArray();
        for (int i = 0; i < layerIds.length; i++) {
            this.getParts()[i].setId(layerIds[i]);
        }

        this.mobileChunk.onChunkLoad();
        this.readMovingWorldSpawnData(data);
    }

    @Override
    public boolean shouldRender(double camX, double camY, double camZ) {
        double d0 = this.getX() - camX;
        double d1 = this.getY() - camY;
        double d2 = this.getZ() - camZ;
        double d3 = d0 * d0 + d1 * d1 + d2 * d2;
        return this.shouldRenderAtSqrDistance(d3);
    }

    public abstract void handleControl(double horvel);

    public abstract void readMovingWorldSpawnData(ByteBuf data);

    public abstract float getXRenderScale();

    public abstract float getYRenderScale();

    public abstract float getZRenderScale();

    public abstract MovingWorldAssemblyInteractor getAssemblyInteractor();

    public abstract void setAssemblyInteractor(MovingWorldAssemblyInteractor interactor);
}
