package com.tridevmc.davincisvessels;

import com.tridevmc.movingworld.api.MobileStructure;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.Optional;

final class ShipEngine extends EngineData {
    ShipEngine(ServerLevel level, BlockPos pos, MobileStructure.Part part) {
        super(pos, part.state());
        setLevel(level);
        loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(),
                part.data().orElseThrow()));
    }

    record Burn(int ticks, MobileStructure.Part engine) {}

    @Override
    public void setChanged() {
        // Detached engines must never notify the terrain at their former position.
    }

    MobileStructure.Part snapshot(ServerLevel level, MobileStructure.Part part) {
        return new MobileStructure.Part(part.offset(), part.state(),
                Optional.of(saveWithFullMetadata(level.registryAccess())));
    }

    Optional<Burn> burn(ServerLevel level, MobileStructure.Part part) {
        for (int slot = 0; slot < SLOTS; slot++) {
            var fuel = getItem(slot);
            if (fuel.isEmpty()) continue;
            int duration = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL,
                    CookingFuel::burnTime, getLootContext(level, fuel), 0);
            if (duration <= 0) continue;
            var remainder = fuel.getCraftingRemainder();
            if (remainder != null && fuel.getCount() > 1) continue;
            fuel.shrink(1);
            if (remainder != null) setItem(slot, remainder.create());
            return Optional.of(new Burn(duration, snapshot(level, part)));
        }
        return Optional.empty();
    }
}
