package com.tridevmc.movingworld.common.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

public class BlockDensityData {

    private final Block block;
    private final float density;

    public BlockDensityData(Block block, float density) {
        this.block = block;
        this.density = density;
    }

    /**
     * Reads a config entry in the form 'minecraft:stone=1.0', returns null if it isn't valid.
     */
    @Nullable
    public static BlockDensityData fromString(String s) {
        String[] data = s.split("=");
        Identifier blockKey = Identifier.tryParse(data[0]);
        if (data.length != 2 || blockKey == null || !BuiltInRegistries.BLOCK.containsKey(blockKey)) {
            return null;
        }
        try {
            return new BlockDensityData(BuiltInRegistries.BLOCK.getValue(blockKey), Float.parseFloat(data[1]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Block getBlock() {
        return block;
    }

    public float getDensity() {
        return density;
    }
}
