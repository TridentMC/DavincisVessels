package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.davincisvessels.common.content.block.BlockAnchorPoint;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkDisassembler;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class TileAnchorPoint extends BlockEntity {
    private static final String ID = "DockId";
    private static final String LINKS = "Links";
    private final Map<UUID, BlockPos> links = new LinkedHashMap<>();
    private UUID id = UUID.randomUUID();

    public TileAnchorPoint(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileAnchorPoint.get(), pos, state);
    }

    public void pair(ItemStack anchor) {
        CustomData.update(DataComponents.CUSTOM_DATA, anchor, tag -> {
            var partner = new CompoundTag();
            partner.store("id", UUIDUtil.CODEC, id);
            partner.store("pos", BlockPos.CODEC, worldPosition);
            tag.put("Partner", partner);
            tag.putBoolean("ShipAnchor", !ship());
        });
    }

    public void place(ItemStack anchor) {
        var tag = anchor.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var partner = tag.getCompoundOrEmpty("Partner");
        var partnerId = partner.read("id", UUIDUtil.CODEC);
        var pos = partner.read("pos", BlockPos.CODEC);
        if (partnerId.isEmpty() || pos.isEmpty()) return;
        boolean ship = tag.getBooleanOr("ShipAnchor", true);
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlockAnchorPoint.SHIP, ship));
        links.put(partnerId.get(), pos.get());
        setChanged();
        reconnect();
    }

    public boolean ship() {
        return getBlockState().getValue(BlockAnchorPoint.SHIP);
    }

    public List<BlockPos> positions() {
        return List.copyOf(links.values());
    }

    public void reconnect() {
        for (var link : links.entrySet()) {
            if (level.hasChunkAt(link.getValue()) && level.getBlockEntity(link.getValue()) instanceof TileAnchorPoint other
                    && Objects.equals(other.id, link.getKey()) && other.ship() != ship()) {
                other.links.put(id, worldPosition);
                other.setChanged();
            }
        }
    }

    public void switchType() {
        for (var link : links.entrySet()) {
            if (level.hasChunkAt(link.getValue()) && level.getBlockEntity(link.getValue()) instanceof TileAnchorPoint other
                    && Objects.equals(other.id, link.getKey())) {
                other.links.remove(id);
                other.setChanged();
            }
        }
        links.clear();
        id = UUID.randomUUID();
        level.setBlockAndUpdate(worldPosition, getBlockState().cycle(BlockAnchorPoint.SHIP));
        setChanged();
    }

    public static BlockPos landing(ServerLevel level, BlockPos origin, MobileChunk aligned) {
        for (var part : aligned.parts()) {
            if (!part.state().is(DavincisVesselsMod.CONTENT.blockAnchorPoint.get()) || !part.state().getValue(BlockAnchorPoint.SHIP)) continue;
            var data = part.data().orElseThrow();
            var aboard = origin.offset(part.offset());
            for (var link : data.getListOrEmpty(LINKS)) {
                var tag = link.asCompound().orElseThrow();
                var pos = tag.read("pos", BlockPos.CODEC).orElseThrow();
                if (aboard.distManhattan(pos) > 12 || !level.hasChunkAt(pos)) continue;
                if (!(level.getBlockEntity(pos) instanceof TileAnchorPoint dock) || dock.ship()
                        || !Objects.equals(dock.id, tag.read("id", UUIDUtil.CODEC).orElseThrow())) continue;
                var candidate = pos.above().subtract(part.offset());
                if (ChunkDisassembler.fits(level, candidate, aligned)) return candidate;
            }
        }
        return origin;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        id = input.read(ID, UUIDUtil.CODEC).orElseGet(UUID::randomUUID);
        links.clear();
        for (var link : input.childrenListOrEmpty(LINKS)) {
            links.put(link.read("id", UUIDUtil.CODEC).orElseThrow(), link.read("pos", BlockPos.CODEC).orElseThrow());
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(ID, UUIDUtil.CODEC, id);
        var list = output.childrenList(LINKS);
        links.forEach((key, pos) -> {
            var link = list.addChild();
            link.store("id", UUIDUtil.CODEC, key);
            link.store("pos", BlockPos.CODEC, pos);
        });
    }
}
