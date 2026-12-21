package com.tridevmc.davincisvessels;

import com.tridevmc.movingworld.api.MobileStructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class AnchorData extends BlockEntity {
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

    AnchorData(BlockPos pos, BlockState state) {
        super(DavincisVessels.ANCHOR_DATA.get(), pos, state);
    }

    void pair(ItemStack anchor) {
        CustomData.update(DataComponents.CUSTOM_DATA, anchor, tag -> {
            tag.store("Partner", Relation.CODEC, new Relation(id, worldPosition));
            tag.putBoolean("ShipAnchor", !ship());
        });
    }

    void place(ItemStack anchor) {
        var tag = anchor.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.read("Partner", Relation.CODEC).ifPresent(partner -> {
            boolean ship = tag.getBooleanOr("ShipAnchor", true);
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(AnchorBlock.SHIP, ship));
            remember(partner);
            reconnect();
        });
    }

    boolean ship() {
        return getBlockState().getValue(AnchorBlock.SHIP);
    }

    List<BlockPos> positions() {
        return links.stream().map(Relation::pos).toList();
    }

    private void remember(Relation partner) {
        links.removeIf(link -> link.id.equals(partner.id));
        links.add(partner);
        setChanged();
    }

    void reconnect() {
        for (var link : links) {
            if (level.hasChunkAt(link.pos) && level.getBlockEntity(link.pos) instanceof AnchorData other
                    && other.id.equals(link.id) && other.ship() != ship()) {
                other.remember(new Relation(id, worldPosition));
            }
        }
    }

    void switchType() {
        for (var link : links) {
            if (level.hasChunkAt(link.pos) && level.getBlockEntity(link.pos) instanceof AnchorData other
                    && other.id.equals(link.id)) {
                other.links.removeIf(relation -> relation.id.equals(id));
                other.setChanged();
            }
        }
        links.clear();
        id = UUID.randomUUID();
        level.setBlockAndUpdate(worldPosition, getBlockState().cycle(AnchorBlock.SHIP));
        setChanged();
    }

    static BlockPos landing(ServerLevel level, BlockPos origin, MobileStructure aligned) {
        for (var part : aligned.parts()) {
            if (!part.state().is(DavincisVessels.ANCHOR.get()) || !part.state().getValue(AnchorBlock.SHIP)) continue;
            var data = part.data().orElseThrow();
            var links = data.read(LINKS, RELATIONS).orElse(List.of());
            var aboard = origin.offset(part.offset());
            for (var link : links) {
                if (aboard.distManhattan(link.pos) > 12 || !level.hasChunkAt(link.pos)) continue;
                if (!(level.getBlockEntity(link.pos) instanceof AnchorData dock)
                        || !dock.id.equals(link.id) || dock.ship()) continue;
                var candidate = link.pos.above().subtract(part.offset());
                if (aligned.fits(level, candidate)) return candidate;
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
