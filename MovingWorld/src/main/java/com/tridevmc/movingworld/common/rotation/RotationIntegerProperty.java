package com.tridevmc.movingworld.common.rotation;

import com.tridevmc.movingworld.api.rotation.IRotationProperty;
import com.tridevmc.movingworld.common.util.RotationHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Objects;

public class RotationIntegerProperty implements IRotationProperty<Integer> {

    @Override
    public <V extends Integer> BlockState rotate(Property<Integer> property, BlockState blockState, boolean ccw) {
        IntegerProperty intProp = (IntegerProperty) property;
        int propVal = blockState.getValue(intProp);

        if (Objects.equals(intProp.getName(), "rotation") && isValidRotationProperty(property)) {
            for (int i = 0; i <= 3; i++) {
                propVal = RotationHelper.INSTANCE.rotateInteger(propVal, 0, 15, ccw);
            }
            blockState = blockState.setValue(intProp, propVal);
        }

        return blockState;
    }

    boolean isValidRotationProperty(Property property) {
        IntegerProperty intProp = (IntegerProperty) property;

        return intProp.getPossibleValues().contains(0) && intProp.getPossibleValues().contains(15)
                && (!intProp.getPossibleValues().contains(-1) && !intProp.getPossibleValues().contains(16));
    }

}
