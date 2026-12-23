package com.tridevmc.movingworld.common.util;

import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.config.BlockDensityData;
import com.tridevmc.movingworld.common.config.MovingWorldConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class MaterialDensity {
    public static final float WATER_DENSITY = 1.000F;
    public static final float DEFAULT_DENSITY = 0.34f;

    private static Map<SoundType, Float> materialDensityMap = new HashMap<>();
    private static Map<String, Float> blockDensityMap = new HashMap<>();

    public static void loadConfig(MovingWorldConfig config) {
        materialDensityMap.clear();
        blockDensityMap.clear();
        forEach(config.materialDensities, data -> addDensity(data.getBlock().defaultBlockState().getSoundType(), data.getDensity()));
        forEach(config.blockDensities, data -> addDensity(data.getBlock(), data.getDensity()));
    }

    private static void forEach(List<String> densities, Consumer<BlockDensityData> consumer) {
        for (String entry : densities) {
            BlockDensityData data = BlockDensityData.fromString(entry);
            if (data == null) {
                MovingWorldMod.LOG.warn("Ignoring invalid density entry " + entry);
            } else {
                consumer.accept(data);
            }
        }
    }

    public static void addDensity(SoundType mat, float dens) {
        materialDensityMap.put(mat, dens);
    }

    public static void addDensity(Block block, float dens) {
        blockDensityMap.put(BuiltInRegistries.BLOCK.getKey(block).toString(), dens);
    }

    public static float getDensity(BlockState state) {
        if (state == null) return DEFAULT_DENSITY;
        Float f = blockDensityMap.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        if (f != null) return f;
        return getDensity(state.getSoundType());
    }

    public static float getDensity(SoundType mat) {
        Float f = materialDensityMap.get(mat);
        if (f != null) return f;
        return DEFAULT_DENSITY;
    }
}
