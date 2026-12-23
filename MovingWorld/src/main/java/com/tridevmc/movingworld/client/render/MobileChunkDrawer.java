package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

// Draws the uploaded geometry of every visible ship straight after the terrain, before the water.
@EventBusSubscriber(modid = MovingWorldMod.MOD_ID, value = Dist.CLIENT)
public class MobileChunkDrawer {
    private static final List<Draw> DRAWS = new ArrayList<>();
    private static final RenderPipeline SOLID = pipeline("solid").build();
    private static final RenderPipeline CUTOUT = pipeline("cutout").withShaderDefine("ALPHA_CUTOUT", 0.5F).build();

    private static RenderPipeline.Builder pipeline(String name) {
        return RenderPipeline.builder(RenderPipelines.BLOCK_SNIPPET)
                .withLocation(Identifier.fromNamespaceAndPath(MovingWorldMod.MOD_ID, "pipeline/mobile_chunk_" + name))
                .withVertexShader(Identifier.fromNamespaceAndPath(MovingWorldMod.MOD_ID, "core/mobile_chunk"))
                .withColorTargetState(ColorTargetState.DEFAULT);
    }

    public static void submit(List<MobileChunkSection> sections, Matrix4fc shipMatrix, Matrix4fc viewMatrix) {
        int indexCount = sections.stream().mapToInt(MobileChunkSection::maxIndexCount).max().orElse(0);
        if (indexCount == 0) {
            return;
        }

        // Buffers can't be written during the pass, so everything it needs is prepared here.
        RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).requestIndexCount(indexCount);
        GpuBufferSlice transform = RenderSystem.getDynamicUniforms().writeTransform(new DynamicGpuData.Transform(
                new Matrix4f(viewMatrix), new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f(shipMatrix)));
        DRAWS.add(new Draw(sections, transform));
    }

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(SOLID);
        event.registerPipeline(CUTOUT);
    }

    @SubscribeEvent
    public static void onAfterOpaqueBlocks(RenderLevelStageEvent.AfterOpaqueBlocks event) {
        if (DRAWS.isEmpty()) {
            return;
        }

        RenderPass pass = event.getRenderPass();
        Minecraft minecraft = Minecraft.getInstance();
        pass.setUniform("Sampler0", minecraft.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getTextureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true));
        pass.setUniform("Sampler2", minecraft.gameRenderer.lightmap(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        drawLayer(pass, ChunkSectionLayer.SOLID, SOLID);
        drawLayer(pass, ChunkSectionLayer.CUTOUT, CUTOUT);
        DRAWS.clear();
    }

    // Ships aren't removed one by one when leaving a world, so their buffers are freed here.
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel level) {
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof EntityMovingWorld movingWorld) {
                    ((MobileChunkClient) movingWorld.getMobileChunk()).getRenderer().markRemoved();
                }
            }
        }
    }

    private static void drawLayer(RenderPass pass, ChunkSectionLayer layer, RenderPipeline pipeline) {
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
        pass.setIndexBuffer(indices.getBuffer(), indices.type());
        for (Draw draw : DRAWS) {
            pass.setUniform("DynamicTransforms", draw.transform());
            draw.sections().forEach(section -> section.draw(pass, layer));
        }
    }

    private record Draw(List<MobileChunkSection> sections, GpuBufferSlice transform) {
    }
}
