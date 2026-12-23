package com.tridevmc.movingworld.common.util;

import com.google.common.collect.Maps;
import com.tridevmc.movingworld.api.rotation.IRotationBlock;
import com.tridevmc.movingworld.api.rotation.IRotationProperty;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;
import com.tridevmc.movingworld.common.rotation.RotationEnumProperty;
import com.tridevmc.movingworld.common.rotation.RotationIntegerProperty;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class RotationHelper {

    public static final RotationHelper INSTANCE = new RotationHelper();

    private final Map<Class<? extends Property>, IRotationProperty> rotationProperties = Maps.newHashMap();
    private final Map<Class<? extends Block>, IRotationBlock> rotationBlocks = Maps.newHashMap();

    private RotationHelper() {
        this.rotationProperties.put(EnumProperty.class, new RotationEnumProperty());
        this.rotationProperties.put(IntegerProperty.class, new RotationIntegerProperty());
    }

    public LocatedBlock rotateBlock(LocatedBlock locatedBlock, boolean ccw) {
        BlockState blockState = locatedBlock.state;
        if (locatedBlock.state != null) {
            IRotationBlock rotationBlock = this.getRotationBlock(locatedBlock.getBlock());
            if (rotationBlock != null) {
                locatedBlock = rotationBlock.rotate(locatedBlock, ccw);

                if (rotationBlock.fullRotation())
                    return locatedBlock;
            }

            BlockState rotated = blockState.rotate(ccw ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90);
            if (!Objects.equals(rotated, blockState)) {
                return new LocatedBlock(rotated, locatedBlock.tile, locatedBlock.pos, locatedBlock.posNoOffset);
            }

            for (Property prop : blockState.getProperties()) {
                IRotationProperty rotationProperty = this.getRotationProperty(prop);
                if (rotationProperty != null) {
                    // Custom rotation property found.
                    blockState = rotationProperty.rotate(prop, blockState, ccw);
                }
            }
        }

        return new LocatedBlock(blockState, locatedBlock.tile, locatedBlock.pos, locatedBlock.posNoOffset);
    }

    public void registerRotationProperty(Class<? extends Property> property, IRotationProperty rotationProperty) {
        this.rotationProperties.put(property, rotationProperty);
    }

    public void registerRotationBlock(Class<? extends Block> block, IRotationBlock rotationBlock) {
        this.rotationBlocks.put(block, rotationBlock);
    }

    public IRotationProperty getRotationProperty(Property property) {
        if (property instanceof IRotationProperty) {
            return (IRotationProperty) property;
        } else {
            IRotationProperty rotationProperty = this.rotationProperties.get(property.getClass());
            if (rotationProperty == null) {
                Optional<IRotationProperty> first = this.rotationProperties.entrySet().stream()
                        .filter(e -> e.getKey().isAssignableFrom(property.getClass()))
                        .map(Map.Entry::getValue)
                        .findFirst();

                rotationProperty = first.orElse(null);
            }

            return rotationProperty;
        }
    }

    public IRotationBlock getRotationBlock(Block block) {
        if (block instanceof IRotationBlock) {
            return (IRotationBlock) block;
        } else {
            IRotationBlock rotationBlock = this.rotationBlocks.get(block.getClass());
            if (rotationBlock == null) {
                Optional<IRotationBlock> first = this.rotationBlocks.entrySet().stream()
                        .filter(e -> e.getKey().isAssignableFrom(block.getClass()))
                        .map(Map.Entry::getValue)
                        .findFirst();

                rotationBlock = first.orElse(null);
            }

            return rotationBlock;
        }
    }

    public int rotateInteger(int integer, int min, int max, boolean ccw) {
        int result = integer;

        if (!ccw) {
            if (result + 1 > max)
                result = min;
            else
                result = result + 1;
        } else {
            if (result - 1 < min)
                result = max;
            else
                result = result - 1;
        }

        return result;
    }

}
