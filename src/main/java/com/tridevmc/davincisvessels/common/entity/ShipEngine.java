package com.tridevmc.davincisvessels.common.entity;

import com.tridevmc.davincisvessels.common.tileentity.TileEngine;
import com.tridevmc.movingworld.common.chunk.LocatedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.Objects;
import java.util.Optional;

final class ShipEngine extends TileEngine {
    ShipEngine(ServerLevel level, BlockPos pos, LocatedBlock part) {
        super(pos, part.state());
        setLevel(level);
        loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(),
                part.data().orElseThrow()));
    }

    record Burn(int ticks, LocatedBlock engine) {}

    @Override
    public void setChanged() {
        // Detached engines must never notify the terrain at their former position.
    }

    LocatedBlock snapshot(ServerLevel level, LocatedBlock part) {
        return new LocatedBlock(part.offset(), part.state(),
                Optional.of(saveWithFullMetadata(level.registryAccess())));
    }

    Optional<Burn> burn(ServerLevel level, LocatedBlock part) {
        for (int slot = 0; slot < SLOTS; slot++) {
            var fuel = getItem(slot);
            if (fuel.isEmpty()) continue;
            int duration = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL,
                    CookingFuel::burnTime, getLootContext(level, fuel), 0);
            if (duration <= 0) continue;
            var remainder = fuel.getCraftingRemainder();
            if (Objects.nonNull(remainder) && fuel.getCount() > 1) continue;
            fuel.shrink(1);
            if (Objects.nonNull(remainder)) setItem(slot, remainder.create());
            return Optional.of(new Burn(duration, snapshot(level, part)));
        }
        return Optional.empty();
    }
}
