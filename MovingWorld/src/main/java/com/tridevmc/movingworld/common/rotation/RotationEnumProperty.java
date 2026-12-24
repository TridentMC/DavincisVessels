package com.tridevmc.movingworld.common.rotation;

import com.tridevmc.movingworld.api.rotation.IRotationProperty;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public class RotationEnumProperty<T extends Enum<T> & StringRepresentable> implements IRotationProperty<T> {

    @SuppressWarnings("unchecked")
    @Override
    public <V extends T> BlockState rotate(Property<T> property, BlockState blockState, boolean ccw) {
        V propertyValue = (V) blockState.getValue(property);

        if (propertyValue instanceof Direction) {
            Direction direction = (Direction) propertyValue;

            if (direction.get2DDataValue() != -1) {
                if (!ccw)
                    blockState = blockState.setValue(property, (V) direction.getClockWise());
                else
                    blockState = blockState.setValue(property, (V) direction.getCounterClockWise());
            }
        } else if (propertyValue instanceof Direction.Axis) {
            Direction.Axis axis = (Direction.Axis) propertyValue;

            axis = axis == Direction.Axis.X ? Direction.Axis.Z : axis == Direction.Axis.Z ? Direction.Axis.X : axis;

            blockState = blockState.setValue(property, (V) axis);
        }

        return blockState;
    }
}
