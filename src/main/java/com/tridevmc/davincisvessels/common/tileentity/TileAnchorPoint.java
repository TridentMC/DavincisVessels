package com.tridevmc.davincisvessels.common.tileentity;

import com.tridevmc.davincisvessels.common.content.block.BlockAnchorPoint;
import com.tridevmc.davincisvessels.DavincisVesselsMod;
import com.tridevmc.movingworld.common.chunk.assembly.ChunkDisassembler;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class TileAnchorPoint extends BlockEntity {
    private record Relation(UUID id, BlockPos pos) {
        static final Codec<Relation> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Relation::id),
                BlockPos.CODEC.fieldOf("pos").forGetter(Relation::pos)
        ).apply(builder, Relation::new));
    }

    private static final String ID = "DockId";
    private static final String LINKS = "Links";
    private static final Codec<List<Relation>> RELATIONS = Relation.CODEC.listOf();
    private final List<Relation> links = new ArrayList<>();
    private UUID id = UUID.randomUUID();

    public TileAnchorPoint(BlockPos pos, BlockState state) {
        super(DavincisVesselsMod.CONTENT.tileAnchorPoint.get(), pos, state);
    }

    public void pair(ItemStack anchor) {
        CustomData.update(DataComponents.CUSTOM_DATA, anchor, tag -> {
            tag.store("Partner", Relation.CODEC, new Relation(id, worldPosition));
            tag.putBoolean("ShipAnchor", !ship());
        });
    }

    public void place(ItemStack anchor) {
        var tag = anchor.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.read("Partner", Relation.CODEC).ifPresent(partner -> {
            boolean ship = tag.getBooleanOr("ShipAnchor", true);
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlockAnchorPoint.SHIP, ship));
            remember(partner);
            reconnect();
        });
    }

    public boolean ship() {
        return getBlockState().getValue(BlockAnchorPoint.SHIP);
    }

    public List<BlockPos> positions() {
        return links.stream().map(Relation::pos).toList();
    }

    private void remember(Relation partner) {
        links.removeIf(link -> Objects.equals(link.id, partner.id));
        links.add(partner);
        setChanged();
    }

    public void reconnect() {
        for (var link : links) {
            if (level.hasChunkAt(link.pos) && level.getBlockEntity(link.pos) instanceof TileAnchorPoint other
                    && Objects.equals(other.id, link.id) && other.ship() != ship()) {
                other.remember(new Relation(id, worldPosition));
            }
        }
    }

    public void switchType() {
        for (var link : links) {
            if (level.hasChunkAt(link.pos) && level.getBlockEntity(link.pos) instanceof TileAnchorPoint other
                    && Objects.equals(other.id, link.id)) {
                other.links.removeIf(relation -> Objects.equals(relation.id, id));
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
            var links = data.read(LINKS, RELATIONS).orElse(List.of());
            var aboard = origin.offset(part.offset());
            for (var link : links) {
                if (aboard.distManhattan(link.pos) > 12 || !level.hasChunkAt(link.pos)) continue;
                if (!(level.getBlockEntity(link.pos) instanceof TileAnchorPoint dock)
                        || !Objects.equals(dock.id, link.id) || dock.ship()) continue;
                var candidate = link.pos.above().subtract(part.offset());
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
        links.addAll(input.read(LINKS, RELATIONS).orElse(List.of()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(ID, UUIDUtil.CODEC, id);
        output.store(LINKS, RELATIONS, links);
    }
}
