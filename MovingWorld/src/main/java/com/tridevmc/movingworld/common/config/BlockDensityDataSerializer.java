package com.tridevmc.movingworld.common.config;

import com.tridevmc.compound.config.IConfigObjectSerializer;
import com.tridevmc.compound.config.RegisteredConfigObjectSerializer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

@RegisteredConfigObjectSerializer("movingworld")
public class BlockDensityDataSerializer implements IConfigObjectSerializer<BlockDensityData> {
    @Override
    public String toString(Class aClass, BlockDensityData o) {
        if (o == null)
            return "null";

        return String.format("%s=%s", BuiltInRegistries.BLOCK.getKey(o.getBlock()).toString(), o.getDensity());
    }

    @Override
    public BlockDensityData fromString(Class aClass, String s) {
        if (s.equals("null"))
            return null;

        String[] data = s.split("=");
        Identifier blockKey = Identifier.parse(data[0]);
        float density = Float.valueOf(data[1]);
        if (BuiltInRegistries.BLOCK.containsKey(blockKey)) {
            return new BlockDensityData(BuiltInRegistries.BLOCK.getValue(blockKey), density);
        } else {
            return null;
        }
    }

    @Override
    public String defaultListValue(Class aClass) {
        return "minecraft:stone=1.0";
    }

    @Override
    public boolean accepts(Class aClass) {
        return aClass.equals(BlockDensityData.class);
    }
}
