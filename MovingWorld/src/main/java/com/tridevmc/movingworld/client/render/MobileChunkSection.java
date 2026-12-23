package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

// The uploaded geometry for 16x16x16 blocks of a ship, positioned relative to the ship.
public class MobileChunkSection implements AutoCloseable {
    private final SectionPos position;
    private final Map<ChunkSectionLayer, Mesh> meshes = new EnumMap<>(ChunkSectionLayer.class);
    private Optional<TranslucentMesh> translucentMesh = Optional.empty();
    private int light;

    private static final int BUFFER_SIZE = 1 << 16;

    public MobileChunkSection(SectionPos position) {
        this.position = position;
    }

    public void compile(MobileChunk chunk, ShipBlockView view, MobileChunkRenderer.Settings settings) {
        this.close();
        this.light = view.sampleLight(this.position);
        ModelBlockRenderer renderer = new ModelBlockRenderer(settings.ambientOcclusion(), true, Minecraft.getInstance().getBlockColors());
        try (ByteBufferBuilder solidBuffer = new ByteBufferBuilder(BUFFER_SIZE);
             ByteBufferBuilder cutoutBuffer = new ByteBufferBuilder(BUFFER_SIZE);
             ByteBufferBuilder translucentBuffer = new ByteBufferBuilder(BUFFER_SIZE)) {
            BufferBuilder solid = new BufferBuilder(solidBuffer, PrimitiveTopology.QUADS, ChunkSectionLayer.SOLID.vertexFormat());
            BufferBuilder cutout = new BufferBuilder(cutoutBuffer, PrimitiveTopology.QUADS, ChunkSectionLayer.CUTOUT.vertexFormat());
            BufferBuilder translucent = new BufferBuilder(translucentBuffer, PrimitiveTopology.QUADS, ChunkSectionLayer.TRANSLUCENT.vertexFormat());
            BlockPos origin = this.position.origin();
            for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(15, 15, 15))) {
                BlockState state = chunk.getBlockState(pos);
                if (!Objects.equals(state.getRenderShape(), RenderShape.MODEL)) {
                    continue;
                }

                boolean forceOpaque = ModelBlockRenderer.forceOpaque(settings.cutoutLeaves(), state);
                BlockQuadOutput output = (x, y, z, quad, instance) -> {
                    BufferBuilder builder = switch (forceOpaque ? ChunkSectionLayer.SOLID : quad.materialInfo().layer()) {
                        case SOLID -> solid;
                        case CUTOUT -> cutout;
                        case TRANSLUCENT -> translucent;
                    };
                    builder.putBlockBakedQuad(x, y, z, quad, instance);
                };
                renderer.tesselateBlock(output, pos.getX(), pos.getY(), pos.getZ(), view, pos, state,
                        settings.models().get(state), state.getSeed(pos));
            }
            this.upload(ChunkSectionLayer.SOLID, solid);
            this.upload(ChunkSectionLayer.CUTOUT, cutout);
            try (MeshData mesh = translucent.build()) {
                this.translucentMesh = Optional.ofNullable(mesh).map(m -> new TranslucentMesh(m, translucentBuffer));
            }
        }
    }

    private void upload(ChunkSectionLayer layer, BufferBuilder builder) {
        try (MeshData mesh = builder.build()) {
            if (mesh != null) {
                GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> "Mobile chunk " + layer.label(), GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
                this.meshes.put(layer, new Mesh(buffer, mesh.drawState().indexCount()));
            }
        }
    }

    public void draw(RenderPass pass, ChunkSectionLayer layer) {
        Mesh mesh = this.meshes.get(layer);
        if (mesh != null) {
            pass.setVertexBuffer(0, mesh.vertices().slice());
            pass.drawIndexed(mesh.indexCount(), 1, 0, 0, 0);
        }
    }

    public boolean isLightOutdated(ShipBlockView view) {
        return this.light != view.sampleLight(this.position);
    }

    @Override
    public void close() {
        this.meshes.values().forEach(mesh -> mesh.vertices().close());
        this.meshes.clear();
        this.translucentMesh.ifPresent(TranslucentMesh::close);
        this.translucentMesh = Optional.empty();
    }

    public int maxIndexCount() {
        return this.meshes.values().stream().mapToInt(Mesh::indexCount).max().orElse(0);
    }

    public float distanceTo(Vector3fc point) {
        BlockPos center = this.position.center();
        return point.distance(center.getX(), center.getY(), center.getZ());
    }

    public Optional<TranslucentMesh> getTranslucentMesh() {
        return this.translucentMesh;
    }

    private record Mesh(GpuBuffer vertices, int indexCount) {
    }
}
