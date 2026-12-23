package com.tridevmc.movingworld.client.render;

import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.material.FluidState;

public class ShipBlockView implements BlockAndTintGetter {
    private final MobileChunk chunk;
    private final ClientLevel level;
    private final Holder<Biome> biome;
    private final double x, z;

    public ShipBlockView(MobileChunk chunk) {
        EntityMovingWorld entity = chunk.getEntityMovingWorld();
        this.chunk = chunk;
        this.level = (ClientLevel) chunk.world;
        this.biome = this.level.getBiome(entity.blockPosition());
        this.x = entity.getX();
        this.z = entity.getZ();
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        return layer == LightLayer.SKY ? LightEngine.MAX_LEVEL : 0;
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
