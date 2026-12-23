package com.tridevmc.movingworld.client.render;

import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

// The blocks of a ship, lit by the part of the world it's currently in.
public class ShipBlockView implements BlockAndTintGetter {
    private final MobileChunk chunk;
    private final ClientLevel level;
    private final Holder<Biome> biome;
    private final double x, y, z;
    private final float sin, cos;

    private static final int LIGHT_SAMPLE_STEP = 5;

    public ShipBlockView(MobileChunk chunk) {
        EntityMovingWorld entity = chunk.getEntityMovingWorld();
        this.chunk = chunk;
        this.level = (ClientLevel) chunk.world;
        this.biome = this.level.getBiome(entity.blockPosition());
        this.x = entity.getX();
        this.y = entity.getY();
        this.z = entity.getZ();
        this.sin = Mth.sin(entity.getYRot() * Mth.DEG_TO_RAD);
        this.cos = Mth.cos(entity.getYRot() * Mth.DEG_TO_RAD);
    }

    // Changes when the light around the section does, without having to look at every block.
    public int sampleLight(SectionPos section) {
        int hash = 1;
        BlockPos origin = section.origin();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < 16; dx += LIGHT_SAMPLE_STEP) {
            for (int dy = 0; dy < 16; dy += LIGHT_SAMPLE_STEP) {
                for (int dz = 0; dz < 16; dz += LIGHT_SAMPLE_STEP) {
                    pos.setWithOffset(origin, dx, dy, dz);
                    hash = 31 * hash + this.getBrightness(LightLayer.SKY, pos) * 16 + this.getBrightness(LightLayer.BLOCK, pos);
                }
            }
        }
        return hash;
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        double dx = pos.getX() + 0.5 - this.chunk.getCenterX();
        double dz = pos.getZ() + 0.5 - this.chunk.getCenterZ();
        return this.level.getBrightness(layer, BlockPos.containing(this.x + dx * this.cos + dz * this.sin,
                this.y + pos.getY() + 0.5 - this.chunk.minY(), this.z - dx * this.sin + dz * this.cos));
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return this.level.getLightEngine();
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return this.level.cardinalLighting();
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver color) {
        return color.getColor(this.biome.value(), this.x + pos.getX(), this.z + pos.getZ());
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return this.chunk.getBlockEntity(pos);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return this.chunk.getBlockState(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight() {
        return this.chunk.getHeight();
    }

    @Override
    public int getMinY() {
        return this.chunk.getMinY();
    }
}
