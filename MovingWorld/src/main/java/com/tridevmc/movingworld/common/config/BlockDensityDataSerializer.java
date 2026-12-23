package com.tridevmc.movingworld.common.config;

import com.tridevmc.compound.config.IConfigObjectSerializer;
import com.tridevmc.compound.config.RegisteredConfigObjectSerializer;
import com.tridevmc.movingworld.MovingWorldMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

@RegisteredConfigObjectSerializer("movingworld")
public class BlockDensityDataSerializer implements IConfigObjectSerializer<BlockDensityData> {
    @Override
    public String toString(Class<BlockDensityData> aClass, BlockDensityData o) {
        if (o == null)
            return "null";

        return String.format("%s=%s", BuiltInRegistries.BLOCK.getKey(o.getBlock()), o.getDensity());
    }

    @Override
    public BlockDensityData fromString(Class<BlockDensityData> aClass, String s) {
        String[] data = s.split("=", 2);
        Identifier blockKey = Identifier.tryParse(data[0]);
        if (data.length == 2 && blockKey != null && BuiltInRegistries.BLOCK.containsKey(blockKey)) {
            try {
                return new BlockDensityData(BuiltInRegistries.BLOCK.getValue(blockKey), Float.parseFloat(data[1]));
            } catch (NumberFormatException e) {
                // Reported below with the rest of the invalid entries.
            }
        }
        MovingWorldMod.LOG.warn("Ignoring invalid density entry {}", s);
        return null;
    }

    @Override
    public boolean accepts(Class<?> aClass) {
        return aClass.equals(BlockDensityData.class);
    }

    @Override
    public String defaultListValue(Class<BlockDensityData> aClass) {
        return "minecraft:stone=0.34";
    }
}
