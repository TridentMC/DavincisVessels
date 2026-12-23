package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.nio.ByteBuffer;

// Uploaded glass and the like, which has to be drawn from back to front to blend properly.
public class TranslucentMesh implements AutoCloseable {
    private final GpuBuffer vertices;
    private final MeshData.SortState sortState;
    private final int indexCount;
    private final Vector3f sortedFrom = new Vector3f(Float.POSITIVE_INFINITY);
    private GpuBuffer indices;

    // Sorting again barely changes anything until the camera has moved by a good part of its distance.
    private static final float RESORT_FACTOR = 0.1F;
    private static final int BUFFER_SIZE = 1 << 12;

    public TranslucentMesh(MeshData mesh, ByteBufferBuilder buffer) {
        this.sortState = mesh.sortQuads(buffer, VertexSorting.DISTANCE_TO_ORIGIN);
        this.vertices = RenderSystem.getDevice().createBuffer(() -> "Mobile chunk translucent", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
        this.indices = uploadIndices(mesh.indexBuffer());
        this.indexCount = mesh.drawState().indexCount();
    }

    private static GpuBuffer uploadIndices(ByteBuffer data) {
        return RenderSystem.getDevice().createBuffer(() -> "Mobile chunk translucent indices", GpuBuffer.USAGE_INDEX, data);
    }

    public void sort(Vector3fc camera, float distance) {
        if (this.sortedFrom.distance(camera) <= Math.max(1, distance * RESORT_FACTOR)) {
            return;
        }

        try (ByteBufferBuilder buffer = new ByteBufferBuilder(BUFFER_SIZE);
             ByteBufferBuilder.Result sorted = this.sortState.buildSortedIndexBuffer(buffer, VertexSorting.byDistance(camera))) {
            this.indices.close();
            this.indices = uploadIndices(sorted.byteBuffer());
            this.sortedFrom.set(camera);
        }
    }

    public void draw(RenderPass pass) {
        pass.setVertexBuffer(0, this.vertices.slice());
        pass.setIndexBuffer(this.indices, this.sortState.indexType());
        pass.drawIndexed(this.indexCount, 1, 0, 0, 0);
    }

    @Override
    public void close() {
        this.vertices.close();
        this.indices.close();
    }
}
