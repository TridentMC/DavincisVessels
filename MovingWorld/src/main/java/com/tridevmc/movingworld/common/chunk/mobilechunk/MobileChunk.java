package com.tridevmc.movingworld.common.chunk.mobilechunk;

import com.google.common.collect.HashBiMap;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.api.IMovingTile;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.chunk.mobilechunk.world.FakeWorld;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import com.tridevmc.movingworld.common.util.AABBRotator;
import com.tridevmc.movingworld.common.util.Vec3dMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributeReader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

public abstract class MobileChunk implements LevelAccessor {

    public static final int CHUNK_SIZE = 16;
    public static final int CHUNK_MEMORY_USING = CHUNK_SIZE * CHUNK_SIZE * CHUNK_SIZE * (4 + 2);    //(16*16*16 shorts and ints)

    public final Level world;
    protected final EntityMovingWorld entityMovingWorld;
    public Map<BlockPos, BlockEntity> chunkTileEntityMap;
    public List<BlockEntity> updatableTiles;
    public boolean isChunkLoaded;
    public boolean isModified;
    public LocatedBlock marker;
    public ArrayList<IMovingTile> movingWorldTileEntities;
    private Map<BlockPos, LevelChunkSection> blockStorageMap;
    private boolean boundsInit;
    private BlockPos minBounds;
    private BlockPos maxBounds;
    private Set<BlockPos> outsideBlocks = Set.of();
    private int blockCount;
    private Holder<Biome> creationSpotBiome;
    private HashBiMap<BlockPos, AABB> boundingBoxes;
    private HashBiMap<BlockPos, AABB> chunkBoundingBoxes;
    private FakeWorld fakeWorld;

    public MobileChunk(Level world, EntityMovingWorld entitymovingWorld) {
        this.world = world;
        this.entityMovingWorld = entitymovingWorld;
        this.blockStorageMap = new HashMap<>(1);
        this.chunkTileEntityMap = new HashMap<>(2);
        this.updatableTiles = new ArrayList<>();
        this.boundingBoxes = HashBiMap.create();
        this.chunkBoundingBoxes = HashBiMap.create();
        this.movingWorldTileEntities = new ArrayList<>();
        this.marker = null;

        this.isChunkLoaded = false;
        this.isModified = false;

        this.boundsInit = false;
        this.minBounds = new BlockPos(-1, -1, -1);
        this.maxBounds = new BlockPos(-1, -1, -1);

        this.blockCount = 0;

        this.creationSpotBiome = world.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.OCEAN);
    }

    public FakeWorld getFakeWorld() {
        if (this.fakeWorld != null) return this.fakeWorld;
        this.fakeWorld = FakeWorld.getFakeWorld(this);
        return this.fakeWorld;
    }

    public EntityMovingWorld getEntityMovingWorld() {
        return this.entityMovingWorld;
    }

    public BlockPos getBlockPosFromBounds(AABB bb) {
        return this.boundingBoxes.inverse().get(bb);
    }

    public Vec3 getWorldPosForChunkPos(BlockPos pos) {
        Vec3 movingWorldPos = this.entityMovingWorld.position();
        movingWorldPos = movingWorldPos.subtract((double) this.maxX() / 2, (double) this.maxY() / 2, (double) this.maxZ() / 2);
        Vec3 returnPos = new Vec3(pos.getX(), pos.getY(), pos.getZ());
        return returnPos.add(movingWorldPos);
    }

    public Vec3 getWorldPosForChunkPos(Vec3 vec) {
        Vec3 movingWorldPos = this.entityMovingWorld.position();
        movingWorldPos = movingWorldPos.subtract((double) this.maxX() / 2, (double) this.maxY() / 2, (double) this.maxZ() / 2);
        Vec3 returnPos = new Vec3(vec.x, vec.y, vec.z);
        return returnPos.add(movingWorldPos);
    }


    public Vec3 getChunkPosForWorldPos(Vec3 pos) {
        Vec3 movingWorldPos = this.entityMovingWorld.position();
        movingWorldPos = movingWorldPos.subtract((double) this.maxX() / 2, (double) this.maxY() / 2, (double) this.maxZ() / 2);
        Vec3 returnPos = new Vec3(pos.x, pos.y, pos.z);
        returnPos = returnPos.subtract(movingWorldPos);
        return returnPos;
    }

    public AABB offsetWorldBBToChunkBB(AABB axisAlignedBB) {
        double minX = axisAlignedBB.minX;
        double minY = axisAlignedBB.minY;
        double minZ = axisAlignedBB.minZ;
        double maxX = axisAlignedBB.maxX;
        double maxY = axisAlignedBB.maxY;
        double maxZ = axisAlignedBB.maxZ;

        Vec3 minVec = new Vec3(minX, minY, minZ);
        Vec3 maxVec = new Vec3(maxX, maxY, maxZ);
        minVec = this.getChunkPosForWorldPos(minVec);
        maxVec = this.getChunkPosForWorldPos(maxVec);

        axisAlignedBB = new AABB(minVec.x, minVec.y, minVec.z, maxVec.x, maxVec.y, maxVec.z);

        return axisAlignedBB;
    }

    public BlockPos shiftToStorageMapPos(BlockPos blockPosition) {
        return new BlockPos(blockPosition.getX() >> 4, blockPosition.getY() >> 4, blockPosition.getZ() >> 4);
    }

    public BlockPos shiftToInternalStoragePos(BlockPos blockPosition) {
        return new BlockPos(blockPosition.getX() & 15, blockPosition.getY() & 15, blockPosition.getZ() & 15);
    }

    public LevelChunkSection getBlockStorage(BlockPos pos) {
        return this.blockStorageMap.get(this.shiftToStorageMapPos(pos));
    }

    public LevelChunkSection getBlockStorageOrCreate(BlockPos blockPos) {
        BlockPos shiftedPos = this.shiftToStorageMapPos(blockPos);
        LevelChunkSection storage = this.blockStorageMap.get(shiftedPos);
        if (storage != null) return storage;
        storage = new LevelChunkSection(this.world.palettedContainerFactory());
        this.blockStorageMap.put(shiftedPos, storage);
        return storage;
    }

    public int getBlockCount() {
        return this.blockCount;
    }

    public float getCenterX() {
        return (this.minBounds.getX() + this.maxBounds.getX()) / 2F;
    }

    public float getCenterY() {
        return (this.minBounds.getY() + this.maxBounds.getY()) / 2F;
    }

    public float getCenterZ() {
        return (this.minBounds.getZ() + this.maxBounds.getZ()) / 2F;
    }

    public int minX() {
        return this.minBounds.getX();
    }

    public int maxX() {
        return this.maxBounds.getX();
    }

    public int minY() {
        return this.minBounds.getY();
    }

    public int maxY() {
        return this.maxBounds.getY();
    }

    public int minZ() {
        return this.minBounds.getZ();
    }

    public int maxZ() {
        return this.maxBounds.getZ();
    }

    @Nullable
    public AABB getLayerBounds(int y) {
        AABB bounds = null;
        for (BlockPos pos : BlockPos.betweenClosed(this.minX(), y, this.minZ(), this.maxX() - 1, y, this.maxZ() - 1)) {
            if (!this.isAirBlock(pos)) {
                AABB block = new AABB(pos);
                bounds = bounds == null ? block : bounds.minmax(block);
            }
        }
        return bounds;
    }

    public Holder<Biome> getCreationSpotBiome() {
        return this.creationSpotBiome;
    }

    public void setCreationSpotBiome(Holder<Biome> biome) {
        this.creationSpotBiome = biome;
    }

    public boolean addBlockWithState(BlockPos pos, BlockState state) {
        if (state == null) return false;

        LevelChunkSection storage = this.getBlockStorageOrCreate(pos);
        BlockPos internalStoragePos = this.shiftToInternalStoragePos(pos);

        BlockState currentState = storage.getBlockState(internalStoragePos.getX(), internalStoragePos.getY(), internalStoragePos.getZ());
        MovingWorldMod.LOG.debug(String.format("Adding block with state: %s, at position %s in a mobile chunk.", state, pos));
        if (currentState.equals(state)) {
            return false;
        }

        storage.setBlockState(internalStoragePos.getX(), internalStoragePos.getY(), internalStoragePos.getZ(), state);

        if (this.boundsInit) {
            int minX = Math.min(this.minBounds.getX(), pos.getX());
            int minY = Math.min(this.minBounds.getY(), pos.getY());
            int minZ = Math.min(this.minBounds.getZ(), pos.getZ());
            int maxX = Math.max(this.maxBounds.getX(), pos.getX() + 1);
            int maxY = Math.max(this.maxBounds.getY(), pos.getY() + 1);
            int maxZ = Math.max(this.maxBounds.getZ(), pos.getZ() + 1);

            this.minBounds = new BlockPos(minX, minY, minZ);
            this.maxBounds = new BlockPos(maxX, maxY, maxZ);
        } else {
            this.boundsInit = true;
            int minX = pos.getX();
            int minY = pos.getY();
            int minZ = pos.getZ();
            int maxX = pos.getX() + 1;
            int maxY = pos.getY() + 1;
            int maxZ = pos.getZ() + 1;

            this.minBounds = new BlockPos(minX, minY, minZ);
            this.maxBounds = new BlockPos(maxX, maxY, maxZ);
        }

        this.blockCount++;
        this.setChunkModified();

        BlockEntity tileentity;
        if (state.hasBlockEntity()) {
            tileentity = this.getBlockEntity(pos);

            if (tileentity == null) {
                this.setBlockEntity(pos, tileentity);
            } else {
                tileentity.setBlockState(state);
            }
        }

        return true;
    }

    public void calculateBounds() {
        for (int i = this.minX(); i < this.maxX(); i++) {
            for (int j = this.minY(); j < this.maxY(); j++) {
                for (int k = this.minZ(); k < this.maxZ(); k++) {
                    BlockPos pos = new BlockPos(i, j, k);
                    this.calculateBlockBounds(pos);
                }
            }
        }
    }

    public AABB calculateBlockBounds(BlockPos pos) {
        BlockState state = this.getBlockState(pos);
        if (state == null) {
            return null;
        }

        if (state.isAir())
            return null;

        VoxelShape shape = state.getCollisionShape(this.getFakeWorld(), pos);
        if (shape.isEmpty())
            return null;

        AABB axisAlignedBB = shape.bounds();
        this.chunkBoundingBoxes.put(pos, axisAlignedBB);

        double maxDX = (double) this.maxX();
        double maxDY = (double) this.maxY();
        double maxDZ = (double) this.maxZ();

        maxDX = maxDX / 2 * -1;
        maxDY = maxDY / 2 * -1;
        maxDZ = maxDZ / 2 * -1;

        axisAlignedBB = axisAlignedBB.move(this.entityMovingWorld.getX() + maxDX - 0.5, this.entityMovingWorld.getY() + maxDY, this.entityMovingWorld.getZ() + maxDZ - 0.5);
        this.boundingBoxes.put(pos, axisAlignedBB);

        return axisAlignedBB;
    }

    public List<AABB> getBoxes() {
        ArrayList<AABB> boxes = new ArrayList<>();
        boxes.addAll(this.boundingBoxes.values());

        return boxes;
    }

    /**
     * Based off of the implementation in net.minecraft.world.Level
     *
     * @return applicable bounding boxes with applicable position.
     */
    public List getCollidingBoundingBoxes(boolean chunkPos, AABB startBox, AABB endBox) {
        ArrayList<AABB> axisAlignedBBs = new ArrayList<>();

        AABB boxUnion = startBox.minmax(endBox);

        if (!chunkPos) {
            for (AABB axisAlignedBB : this.boundingBoxes.values()) {
                if (axisAlignedBB.intersects(boxUnion)) {
                    axisAlignedBBs.add(axisAlignedBB);
                }
            }
        } else {
            for (AABB axisAlignedBB : this.chunkBoundingBoxes.values()) {
                if (axisAlignedBB.intersects(boxUnion)) {
                    axisAlignedBBs.add(axisAlignedBB);
                }
            }
        }

        return axisAlignedBBs;
    }

    public List getCollidingBoundingBoxes(boolean chunkPos, AABB box) {
        ArrayList<AABB> axisAlignedBBs = new ArrayList<>();

        if (!chunkPos) {
            for (AABB axisAlignedBB : this.boundingBoxes.values()) {
                if (axisAlignedBB.intersects(box)) {
                    axisAlignedBBs.add(axisAlignedBB);
                }
            }
        } else {
            for (AABB axisAlignedBB : this.chunkBoundingBoxes.values()) {
                if (axisAlignedBB.intersects(box)) {
                    axisAlignedBBs.add(axisAlignedBB);
                }
            }
        }

        return axisAlignedBBs;
    }

    /**
     * Offsets all the bounding boxes as needed.
     */
    public void updateBlockBounds(float rotationYaw) {
        HashBiMap<BlockPos, AABB> newBoundingBoxes = HashBiMap.create();

        for (AABB bb : this.chunkBoundingBoxes.values()) {
            if (bb != null) {
                BlockPos offset = this.chunkBoundingBoxes.inverse().get(bb);
                float rotationRadians = (float) Math.toRadians(rotationYaw);

                AABB axisAlignedBB = bb;
                BlockPos pos = this.chunkBoundingBoxes.inverse().get(bb);

                double maxDX = (double) this.maxX();
                double maxDY = (double) this.maxY();
                double maxDZ = (double) this.maxZ();

                maxDX = maxDX / 2 * -1;
                maxDY = maxDY / 2 * -1 + 1;
                maxDZ = maxDZ / 2 * -1;


                axisAlignedBB = AABBRotator.rotateAABBAroundY(axisAlignedBB, offset.getX(), offset.getZ(), rotationRadians);
                Vec3 vec3 = new Vec3dMod(maxDX, maxDY, maxDZ).rotateAroundY(rotationRadians);
                axisAlignedBB = axisAlignedBB.move(this.entityMovingWorld.getX() + vec3.x, this.entityMovingWorld.getY() + vec3.y, this.entityMovingWorld.getZ() + vec3.z);

                newBoundingBoxes.put(pos, axisAlignedBB);
            }
        }

        this.boundingBoxes = newBoundingBoxes;
    }

    public boolean setBlockState(LocatedBlock locatedBlock) {
        return this.setBlockState(locatedBlock.pos, locatedBlock.state);
    }

    public boolean setBlockState(BlockPos pos, BlockState state) {
        LevelChunkSection storage = this.getBlockStorage(pos);
        if (storage == null) return this.addBlockWithState(pos, state);

        BlockState checkState = this.getBlockState(pos);
        if (checkState.getBlock().equals(state.getBlock())) {
            return false;
        }
        BlockPos internalStoragePos = this.shiftToInternalStoragePos(pos);

        if (storage.getBlockState(internalStoragePos.getX(), internalStoragePos.getY(), internalStoragePos.getZ()).getBlock() == Blocks.AIR) {
            this.blockCount++;
        }

        storage.setBlockState(internalStoragePos.getX(), internalStoragePos.getY(), internalStoragePos.getZ(), state);
        state = storage.getBlockState(internalStoragePos.getX(), internalStoragePos.getY(), internalStoragePos.getZ());

        if (state.hasBlockEntity()) {
            BlockEntity tileentity = this.getBlockEntity(pos);

            if (tileentity != null) {
                tileentity.setBlockState(state);
            }
        }

        if (this.boundsInit) {
            int minX = Math.min(this.minBounds.getX(), pos.getX());
            int minY = Math.min(this.minBounds.getY(), pos.getY());
            int minZ = Math.min(this.minBounds.getZ(), pos.getZ());
            int maxX = Math.max(this.maxBounds.getX(), pos.getX() + 1);
            int maxY = Math.max(this.maxBounds.getY(), pos.getY() + 1);
            int maxZ = Math.max(this.maxBounds.getZ(), pos.getZ() + 1);

            this.minBounds = new BlockPos(minX, minY, minZ);
            this.maxBounds = new BlockPos(maxX, maxY, maxZ);
        } else {
            this.boundsInit = true;
            int minX = pos.getX();
            int minY = pos.getY();
            int minZ = pos.getZ();
            int maxX = pos.getX() + 1;
            int maxY = pos.getY() + 1;
            int maxZ = pos.getZ() + 1;

            this.minBounds = new BlockPos(minX, minY, minZ);
            this.maxBounds = new BlockPos(maxX, maxY, maxZ);
        }

        this.setChunkModified();
        return true;
    }

    /**
     * Gets the BlockEntity for a given block in this chunk
     */
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        BlockEntity tileentity = this.chunkTileEntityMap.get(pos);

        if (tileentity == null) {
            BlockState blockState = this.getBlockState(pos);
            Block block = blockState.getBlock();

            if (!(block instanceof EntityBlock)) {
                return null;
            }

            tileentity = ((EntityBlock) block).newBlockEntity(pos, blockState);
            if (tileentity == null) {
                return null;
            }
            this.setBlockEntity(pos, tileentity);

            tileentity = this.chunkTileEntityMap.get(pos);
        }

        return tileentity;
    }

    public void setBlockEntity(BlockPos pos, BlockEntity tileentity) {
        if (tileentity == null) {
            this.removeChunkBlockTileEntity(pos);
            return;
        }

        this.setChunkBlockTileEntity(pos, tileentity);
    }

    /**
     * Sets the BlockEntity for a given block in this chunk
     */
    private void setChunkBlockTileEntity(BlockPos pos, BlockEntity newTile) {
        BlockPos chunkPosition = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
        BlockState blockState = this.getBlockState(pos);
        if (!newTile.getBlockPos().equals(chunkPosition)) {
            newTile = BlockEntity.loadStatic(chunkPosition, blockState, newTile.saveWithFullMetadata(this.world.registryAccess()), this.world.registryAccess());
            if (newTile == null) return;
        }
        newTile.setLevel(this.getFakeWorld());
        newTile.clearRemoved();
        if (blockState != null && blockState.hasBlockEntity()) {
            if (this.chunkTileEntityMap.containsKey(chunkPosition)) {
                this.removeChunkBlockTileEntity(chunkPosition); //RIP
            }

            newTile.setBlockState(blockState);
            this.chunkTileEntityMap.put(chunkPosition, newTile);

            if (newTile instanceof IMovingTile) {
                if (!this.movingWorldTileEntities.contains(newTile))
                    this.movingWorldTileEntities.add((IMovingTile) newTile);
                ((IMovingTile) newTile).setParentMovingWorld(this.entityMovingWorld, chunkPosition);
            } else if (blockState.getTicker(this.getFakeWorld(), newTile.getType()) != null && MovingWorldMod.CONFIG.isTileUpdatable(newTile)) {
                this.updatableTiles.add(newTile);
            }
        }
    }

    /**
     * Removes the BlockEntity for a given block in this chunk
     */
    public void removeChunkBlockTileEntity(BlockPos pos) {
        BlockPos chunkPosition = new BlockPos(pos.getX(), pos.getY(), pos.getZ());
        {
            BlockEntity tileentity = this.chunkTileEntityMap.remove(chunkPosition);
            if (tileentity != null) {
                if (tileentity instanceof IMovingTile) {
                    this.movingWorldTileEntities.remove(tileentity);
                    ((IMovingTile) tileentity).setParentMovingWorld(null, pos);
                }
                this.updatableTiles.remove(tileentity);

                tileentity.setRemoved();
            }
        }
    }

    /**
     * Called when this LevelChunk is loaded by the ChunkProvider
     */
    public void onChunkLoad() {
        this.isChunkLoaded = true;
    }

    /**
     * Called when this LevelChunk is unloaded by the ChunkProvider
     */
    public void onChunkUnload() {
        this.isChunkLoaded = false;
    }

    public void setChunkModified() {
        this.isModified = true;
    }

    public boolean isAirBlock(BlockPos pos) {
        BlockState state = this.getBlockState(pos);
        return state == null || state.isAir();
    }

    public boolean isBlockTakingWaterVolume(BlockPos pos) {
        BlockState blockState = this.getBlockState(pos);
        return !blockState.isAir() || this.isEnclosed(pos);
    }

    public boolean isEnclosed(BlockPos pos) {
        return !this.outsideBlocks.contains(pos)
                && pos.getX() >= this.minX() && pos.getX() < this.maxX()
                && pos.getY() >= this.minY() && pos.getY() < this.maxY()
                && pos.getZ() >= this.minZ() && pos.getZ() < this.maxZ();
    }

    public void setOutsideBlocks(Set<BlockPos> outsideBlocks) {
        this.outsideBlocks = outsideBlocks;
    }

    @Override
    public int getHeight() {
        return CHUNK_SIZE;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockPos internalStoragePos = this.shiftToInternalStoragePos(pos);
        LevelChunkSection storage = this.getBlockStorage(pos);
        BlockState state = storage != null ?
                storage.getBlockState(internalStoragePos.getX(), internalStoragePos.getY(), internalStoragePos.getZ()) : null;
        if (state == null || storage == null)
            return Blocks.AIR.defaultBlockState();
        return state;
    }

    @Override
    public Holder<Biome> getBiome(BlockPos pos) {
        return this.creationSpotBiome;
    }

    @Override
    public int getDirectSignal(BlockPos pos, Direction direction) {
        return 0;
    }

    public final int getMemoryUsage() {
        return 2 + this.blockCount * 9; // (3 bytes + 2 bytes (short) + 4 bytes (int) = 9 bytes per block) + 2 bytes (short)
    }

    public boolean needsCustomCollision(AABB axisAlignedBB) {

        boolean retVal = false;

        for (AABB bb : this.boundingBoxes.values()) {
            if (this.bbContainsBB(axisAlignedBB, bb)) {
                retVal = true;
                break;
            }
        }

        return retVal;
    }

    private boolean bbContainsBB(AABB container, AABB axisAlignedBB) {
        Vec3dMod minVec = new Vec3dMod(axisAlignedBB.minX, axisAlignedBB.minY, axisAlignedBB.minZ);
        Vec3 maxVec = new Vec3(axisAlignedBB.maxX, axisAlignedBB.maxY, axisAlignedBB.maxZ);

        if (container.minX < minVec.x || container.minY < minVec.y || container.minZ < minVec.z) {
            return true;
        }
        return container.maxX > maxVec.x || container.maxY > maxVec.y || container.maxZ > maxVec.z;
    }

    public abstract LogicalSide side();

    public void markTileDirty(BlockPos pos) {
        this.setChunkModified();
    }

    @Override
    public LevelTickAccess<Block> getBlockTicks() {
        return BlackholeTickAccess.emptyLevelList();
    }

    @Override
    public LevelTickAccess<Fluid> getFluidTicks() {
        return BlackholeTickAccess.emptyLevelList();
    }

    @Override
    public ChunkAccess getChunk(int chunkX, int chunkZ) {
        return new FakeChunk(this, new ChunkPos(chunkX, chunkZ));
    }

    public Level getWorld() {
        return this.fakeWorld;
    }

    @Override
    public ChunkSource getChunkSource() {
        return this.world.getChunkSource();
    }

    @Override
    public RandomSource getRandom() {
        return this.world.getRandom();
    }

    @Override
    public void playSound(@Nullable Entity player, BlockPos pos, SoundEvent soundIn, SoundSource category, float volume, float pitch) {
        Vec3 worldPosForChunkPos = this.getWorldPosForChunkPos(pos);
        this.world.playSound(player, BlockPos.containing(worldPosForChunkPos), soundIn, category, volume, pitch);
    }

    @Override
    public void addParticle(ParticleOptions particleData, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        Vec3 worldPosForChunkPos = this.getWorldPosForChunkPos(new Vec3(x, y, z));
        this.world.addParticle(particleData, worldPosForChunkPos.x, worldPosForChunkPos.y, worldPosForChunkPos.z, xSpeed, ySpeed, zSpeed);
    }

    @Override
    public int getBrightness(LightLayer type, BlockPos pos) {
        return type == LightLayer.SKY ? LightEngine.MAX_LEVEL : 0;
    }

    @Override
    public int getHeight(Heightmap.Types heightmapType, int x, int z) {
        return 0;
    }

    @Nullable
    @Override
    public Player getNearestPlayer(double x, double y, double z, double distance, Predicate<Entity> predicate) {
        Vec3 worldPosForChunkPos = this.getWorldPosForChunkPos(new Vec3(x, y, z));
        return this.world.getNearestPlayer(worldPosForChunkPos.x, worldPosForChunkPos.y, worldPosForChunkPos.z, distance, predicate);
    }

    @Override
    public int getSkyDarken() {
        return this.world.getSkyDarken();
    }

    @Override
    public WorldBorder getWorldBorder() {
        return this.world.getWorldBorder();
    }

    @Override
    public boolean isUnobstructed(@Nullable Entity entityIn, VoxelShape shape) {
        return false;
    }

    @Override
    public boolean isClientSide() {
        return this.world.isClientSide();
    }

    @Override
    public int getSeaLevel() {
        return 0;
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState newState, int flags, int recursionLeft) {
        return this.setBlockState(pos, newState);
    }

    @Override
    public void levelEvent(@Nullable Entity player, int type, BlockPos pos, int data) {
        this.world.levelEvent(player, type, BlockPos.containing(this.getWorldPosForChunkPos(pos)), data);
    }

    @Override
    public List<Entity> getEntities(@Nullable Entity entityIn, AABB bb, Predicate<? super Entity> predicate) {
        AABB offsetBB = new AABB(getWorldPosForChunkPos(new Vec3(bb.minX, bb.minY, bb.minZ)),
                getWorldPosForChunkPos(new Vec3(bb.maxX, bb.maxY, bb.maxZ)));
        return world.getEntities(entityIn, offsetBB, predicate);
    }

    @Override
    public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> clazz, AABB bb, Predicate<? super T> predicate) {
        AABB offsetBB = new AABB(getWorldPosForChunkPos(new Vec3(bb.minX, bb.minY, bb.minZ)),
                getWorldPosForChunkPos(new Vec3(bb.maxX, bb.maxY, bb.maxZ)));
        return world.getEntities(clazz, offsetBB, predicate);
    }

    @Override
    public List<? extends Player> players() {
        return world.players();
    }

    @Nullable
    @Override
    public ChunkAccess getChunk(int x, int z, ChunkStatus requiredStatus, boolean nonnull) {
        return new FakeChunk(this, new ChunkPos(x, z));
    }

    @Override
    public BlockPos getHeightmapPos(Heightmap.Types heightmapType, BlockPos pos) {
        return pos;
    }

    @Override
    public boolean removeBlock(BlockPos pos, boolean force) {
        LevelChunkSection storage = this.getBlockStorage(pos);
        if (storage == null) return true;

        BlockState state = this.getBlockState(pos);
        if (Objects.equals(state.getBlock(), Blocks.AIR)) {
            return true;
        }
        if (state.isAir()) {
            BlockPos internalStoragePos = this.shiftToInternalStoragePos(pos);
            storage.setBlockState(internalStoragePos.getX(), internalStoragePos.getY(), internalStoragePos.getZ(), Blocks.AIR.defaultBlockState());
            return true;
        }
        return false;
    }

    @Override
    public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> predicate) {
        return predicate.test(this.getBlockState(pos));
    }

    @Override
    public boolean destroyBlock(BlockPos pos, boolean dropBlock, @Nullable Entity breaker, int recursionLeft) {
        Vec3 worldPosForChunkPos = this.getWorldPosForChunkPos(pos);
        BlockPos offsetPos = BlockPos.containing(worldPosForChunkPos);

        BlockState blockState = this.getBlockState(pos);
        if (blockState.isAir()) {
            return false;
        } else {
            FluidState fluidState = this.getFluidState(pos);
            this.world.levelEvent(2001, offsetPos, Block.getId(blockState));
            if (dropBlock) {
                Block.dropResources(blockState, this.world, offsetPos);
            }

            return this.setBlockState(pos, fluidState.createLegacyBlock());
        }
    }

    @Override
    public boolean addFreshEntity(Entity entity) {
        Vec3 positionVector = entity.position();
        positionVector = this.getWorldPosForChunkPos(positionVector);
        entity.setPos(positionVector.x, positionVector.y, positionVector.z);
        return this.world.addFreshEntity(entity);
    }

    @Override
    public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> predicate) {
        return predicate.test(this.getFluidState(pos));
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return this.world.getLightEngine();
    }

    @Override
    public long nextSubTickCount() {
        return this.world.nextSubTickCount();
    }

    @Override
    public LevelData getLevelData() {
        return this.world.getLevelData();
    }

    @Nullable
    @Override
    public MinecraftServer getServer() {
        return this.world.getServer();
    }

    @Override
    public void gameEvent(Holder<GameEvent> event, Vec3 position, GameEvent.Context context) {
        this.world.gameEvent(event, this.getWorldPosForChunkPos(position), context);
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public BiomeManager getBiomeManager() {
        return this.world.getBiomeManager();
    }

    @Override
    public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
        return this.creationSpotBiome;
    }

    @Override
    public DimensionType dimensionType() {
        return this.world.dimensionType();
    }

    @Override
    public RegistryAccess registryAccess() {
        return this.world.registryAccess();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.world.enabledFeatures();
    }

    @Override
    public EnvironmentAttributeReader environmentAttributes() {
        return this.world.environmentAttributes();
    }

    public Collection<BlockPos> getBlockQueue() {
        return Collections.emptyList();
    }

    public Collection<BlockPos> getTileQueue() {
        return Collections.emptyList();
    }

}
