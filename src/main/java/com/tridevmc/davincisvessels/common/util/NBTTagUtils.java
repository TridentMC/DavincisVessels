package com.tridevmc.davincisvessels.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;

public class NBTTagUtils {

    public static void writeVec3iToNBT(CompoundTag tag, String prefix, Vec3i vec3i) {
        if (tag == null || vec3i == null)
            return;

        tag.putInt(prefix + "VecX", vec3i.getX());
        tag.putInt(prefix + "VecY", vec3i.getY());
        tag.putInt(prefix + "VecZ", vec3i.getZ());
    }

    public static BlockPos readVec3iFromNBT(CompoundTag tag, String prefix) {
        return new BlockPos(tag.getIntOr(prefix + "VecX", 0),
                tag.getIntOr(prefix + "VecY", 0),
                tag.getIntOr(prefix + "VecZ", 0));
    }

}
