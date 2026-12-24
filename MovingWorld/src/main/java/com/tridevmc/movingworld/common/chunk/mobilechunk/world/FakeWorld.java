package com.tridevmc.movingworld.common.chunk.mobilechunk.world;

import com.tridevmc.movingworld.common.chunk.mobilechunk.FakeChunk;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.EntityLookup;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import net.neoforged.fml.LogicalSide;
import net.neoforged.neoforge.entity.PartEntity;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * A wrapper for MobileChunks, used to give blocks accurate information about it's neighbors.
 */
public class FakeWorld extends Level {

    private final LevelEntityGetter<Entity> entities = new LevelEntityGetterAdapter<>(new EntityLookup<>(), new EntitySectionStorage<>(Entity.class, section -> Visibility.HIDDEN));
    private MobileChunk mobileChunk;

    private FakeWorld(boolean remote, Level parentWorld) {
        super((WritableLevelData) parentWorld.getLevelData(), parentWorld.dimension(), parentWorld.registryAccess(), parentWorld.dimensionTypeRegistration(), remote, parentWorld.isDebug(), 0, 0); // no way to get the seed for some reason. very cool update.
    }

    public static FakeWorld getFakeWorld(MobileChunk chunk) {
        FakeWorld retVal = new FakeWorld(chunk.world.isClientSide(), chunk.world);
        retVal.setMobileChunk(chunk);
        return retVal;
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return this.getMobileChunk().getBlockEntity(pos);
    }


    @Override
    public BlockState getBlockState(BlockPos pos) {
        return this.getMobileChunk().getBlockState(pos);
    }

    @Override
    public void playSeededSound(@Nullable Entity player, double x, double y, double z, Holder<SoundEvent> soundIn, SoundSource category, float volume, float pitch, long seed) {
        Vec3 at = mobileChunk.getWorldPosForChunkPos(new Vec3(x, y, z));
        mobileChunk.world.playSeededSound(player, at.x, at.y, at.z, soundIn, category, volume, pitch, seed);
    }

    @Override
    public void playSeededSound(@Nullable Entity player, Entity source, Holder<SoundEvent> soundIn, SoundSource category, float volume, float pitch, long seed) {
        mobileChunk.world.playSeededSound(player, source, soundIn, category, volume, pitch, seed);
    }

    @Override
    public boolean setBlockAndUpdate(BlockPos pos, BlockState state) {
        return this.getMobileChunk().setBlockState(pos, state);
    }

    @Override
    public void sendBlockUpdated(BlockPos pos, BlockState oldState, BlockState newState, int flags) {
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState state, int flags, int recursionLeft) {
        return this.getMobileChunk().setBlock(pos, state, flags, recursionLeft);
    }

    @Override
    public void setBlockEntity(BlockEntity tileEntityIn) {
        this.getMobileChunk().setBlockEntity(tileEntityIn.getBlockPos(), tileEntityIn);
    }

    @Override
    public void removeBlockEntity(BlockPos pos) {
        this.getMobileChunk().removeChunkBlockTileEntity(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Nullable
    @Override
    public Entity getEntity(int id) {
        return null;
    }

    @Override
    public void blockEntityChanged(BlockPos pos) {
        this.getMobileChunk().setChunkModified();
        if (this.getMobileChunk().side() == LogicalSide.SERVER) {
            this.getMobileChunk().markTileDirty(pos);
        }
    }

    private boolean isValidPosition(BlockPos pos) {
        return pos.getX() >= this.getMobileChunk().minX() && pos.getZ() >= this.getMobileChunk().minZ() && pos.getX() < this.getMobileChunk().maxX() && pos.getZ() < this.getMobileChunk().maxZ() && pos.getY() >= 0 && pos.getY() < this.getMobileChunk().maxY();
    }

    @Override
    public int getBrightness(LightLayer type, BlockPos pos) {
        return this.getMobileChunk().getBrightness(type, pos);
    }

    @Override
    public long getGameTime() {
        return this.getParentWorld().getGameTime();
    }

    @Override
    public void destroyBlockProgress(int breakerId, BlockPos pos, int progress) {
        // NO-OP
    }

    @Override
    public Scoreboard getScoreboard() {
        return this.getParentWorld().getScoreboard();
    }

    @Override
    public RecipeAccess recipeAccess() {
        return this.getParentWorld().recipeAccess();
    }

    @Override
    public LevelChunk getChunk(int chunkX, int chunkZ) {
        return new FakeChunk(this.getMobileChunk(), new ChunkPos(chunkX, chunkZ));
    }

    public MobileChunk getMobileChunk() {
        return this.mobileChunk;
    }

    public void setMobileChunk(MobileChunk mobileChunk) {
        this.mobileChunk = mobileChunk;
    }

    public Level getParentWorld() {
        return this.getMobileChunk().world;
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
    public void levelEvent(@Nullable Entity player, int type, BlockPos pos, int data) {
        this.getMobileChunk().levelEvent(player, type, pos, data);
    }

    @Override
    public List<? extends Player> players() {
        return this.mobileChunk.world.players();
    }

    @Override
    public MapItemSavedData getMapData(MapId mapName) {
        return mobileChunk.world.getMapData(mapName);
    }

    @Override
    public ChunkSource getChunkSource() {
        return this.mobileChunk.world.getChunkSource();
    }

    @Override
    public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
        return this.getMobileChunk().getCreationSpotBiome();
    }

    @Override
    public boolean hasChunk(int chunkX, int chunkZ) {
        return true;
    }

    @Override
    public boolean isLoaded(BlockPos pos) {
        return true;
    }

    @Override
    public int getSeaLevel() {
        return this.getMobileChunk().getSeaLevel();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.getParentWorld().enabledFeatures();
    }

    @Override
    public WorldBorder getWorldBorder() {
        return this.getParentWorld().getWorldBorder();
    }

    @Override
    public void gameEvent(Holder<GameEvent> event, Vec3 position, GameEvent.Context context) {
        this.getMobileChunk().gameEvent(event, position, context);
    }

    @Override
    public void addParticle(ParticleOptions particle, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        this.getMobileChunk().addParticle(particle, x, y, z, xSpeed, ySpeed, zSpeed);
    }

    @Override
    public void explode(@Nullable Entity source, @Nullable DamageSource damageSource, @Nullable ExplosionDamageCalculator damageCalculator, double x, double y, double z, float radius, boolean fire, ExplosionInteraction interaction, ParticleOptions smallParticles, ParticleOptions largeParticles, WeightedList<ExplosionParticleInfo> blockParticles, Holder<SoundEvent> sound) {
        Vec3 at = this.getMobileChunk().getWorldPosForChunkPos(new Vec3(x, y, z));
        this.getParentWorld().explode(source, damageSource, damageCalculator, at.x, at.y, at.z, radius, fire, interaction, smallParticles, largeParticles, blockParticles, sound);
    }

    @Override
    public String gatherChunkSourceStats() {
        return "";
    }

    @Override
    public void setRespawnData(LevelData.RespawnData respawnData) {
    }

    @Override
    public LevelData.RespawnData getRespawnData() {
        return this.getParentWorld().getRespawnData();
    }

    @Override
    public Collection<? extends PartEntity<?>> dragonParts() {
        return List.of();
    }

    @Override
    public TickRateManager tickRateManager() {
        return this.getParentWorld().tickRateManager();
    }

    @Override
    protected LevelEntityGetter<Entity> getEntities() {
        return this.entities;
    }

    @Override
    public List<Entity> getEntities(@Nullable Entity entity, AABB box, Predicate<? super Entity> predicate) {
        return this.getMobileChunk().getEntities(entity, box, predicate);
    }

    @Override
    public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> type, AABB box, Predicate<? super T> predicate) {
        return this.getMobileChunk().getEntities(type, box, predicate);
    }

    @Override
    public ClockManager clockManager() {
        return this.getParentWorld().clockManager();
    }

    @Override
    public EnvironmentAttributeSystem environmentAttributes() {
        return this.getParentWorld().environmentAttributes();
    }
}
