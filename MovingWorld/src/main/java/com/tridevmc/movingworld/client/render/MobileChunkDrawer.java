package com.tridevmc.movingworld.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.tridevmc.movingworld.MovingWorldMod;
import com.tridevmc.movingworld.common.chunk.mobilechunk.MobileChunkClient;
import com.tridevmc.movingworld.common.entity.EntityMovingWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.oit.OitPipelineSet;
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
import java.util.Comparator;
import java.util.List;

// Draws the uploaded geometry of every visible ship along with the terrain.
@EventBusSubscriber(modid = MovingWorldMod.MOD_ID, value = Dist.CLIENT)
public class MobileChunkDrawer {
    private static final List<Draw> DRAWS = new ArrayList<>();
    private static final RenderPipeline SOLID = pipeline("solid").build();
    private static final RenderPipeline CUTOUT = pipeline("cutout").withShaderDefine("ALPHA_CUTOUT", 0.5F).build();

    private static final RenderPipeline TRANSLUCENT = pipeline("translucent").withShaderDefine("ALPHA_CUTOUT", 0.1F)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build();
    private static final OitPipelineSet OIT_TRANSLUCENT = OitPipelineSet.builder(id("mobile_chunk_translucent"),
                    RenderPipeline.builder(RenderPipelines.GENERIC_BLOCKS_SNIPPET)
                            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                            .withVertexShader(id("core/mobile_chunk"))
                            .withFragmentShader("core/block")
                            .withShaderDefine("ALPHA_CUTOUT", 0.1F))
            .withAccumulateModifier(accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2))
            .build();

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MovingWorldMod.MOD_ID, path);
    }

    private static RenderPipeline.Builder pipeline(String name) {
        return RenderPipeline.builder(RenderPipelines.BLOCK_SNIPPET)
                .withLocation(id("pipeline/mobile_chunk_" + name))
                .withVertexShader(id("core/mobile_chunk"))
                .withColorTargetState(ColorTargetState.DEFAULT);
    }

    public static void submit(List<MobileChunkSection> sections, Matrix4fc shipMatrix, Matrix4fc viewMatrix) {
        if (sections.isEmpty()) {
            return;
        }

        // Buffers can't be written during the pass, so everything it needs is prepared here.
        int indexCount = sections.stream().mapToInt(MobileChunkSection::maxIndexCount).max().orElse(0);
        RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).requestIndexCount(indexCount);
        GpuBufferSlice transform = RenderSystem.getDynamicUniforms().writeTransform(new DynamicGpuData.Transform(
                new Matrix4f(viewMatrix), new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f(shipMatrix)));
        DRAWS.add(new Draw(sections, sortTranslucent(sections, shipMatrix), transform));
    }

    private static List<TranslucentMesh> sortTranslucent(List<MobileChunkSection> sections, Matrix4fc shipMatrix) {
        Vector3f camera = shipMatrix.invert(new Matrix4f()).transformPosition(new Vector3f());
        return sections.stream()
                .filter(section -> section.getTranslucentMesh().isPresent())
                .sorted(Comparator.comparingDouble((MobileChunkSection section) -> section.distanceTo(camera)).reversed())
                .map(section -> {
                    TranslucentMesh mesh = section.getTranslucentMesh().orElseThrow();
                    mesh.sort(camera, section.distanceTo(camera));
                    return mesh;
                }).toList();
    }

    @SubscribeEvent
    public static void onRegisterPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(SOLID);
        event.registerPipeline(CUTOUT);
        event.registerPipeline(TRANSLUCENT);
        event.registerOitPipelineSet(OIT_TRANSLUCENT);
    }

    @SubscribeEvent
    public static void onAfterOpaqueBlocks(RenderLevelStageEvent.AfterOpaqueBlocks event) {
        drawOpaque(event.getRenderPass(), ChunkSectionLayer.SOLID, SOLID);
        drawOpaque(event.getRenderPass(), ChunkSectionLayer.CUTOUT, CUTOUT);
    }

    // Has to come before the water mask, which would hide any glass below the waterline.
    @SubscribeEvent
    public static void onAfterOpaqueFeatures(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        if (!Minecraft.getInstance().gameRenderer.useImprovedTransparency()) {
            drawTranslucent(event.getRenderPass(), TRANSLUCENT);
        }
    }

    @SubscribeEvent
    public static void onOitTranslucent(RenderLevelStageEvent.OitTranslucent event) {
        drawTranslucent(event.getRenderPass(), OIT_TRANSLUCENT.getPipeline(event.getOitStage()));
    }

    @SubscribeEvent
    public static void onAfterLevel(RenderLevelStageEvent.AfterLevel event) {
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

    private static void drawOpaque(RenderPass pass, ChunkSectionLayer layer, RenderPipeline pipeline) {
        if (DRAWS.isEmpty()) {
            return;
        }

        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        bind(pass, pipeline);
        pass.setIndexBuffer(indices.getBuffer(), indices.type());
        for (Draw draw : DRAWS) {
            pass.setUniform("DynamicTransforms", draw.transform());
            draw.sections().forEach(section -> section.draw(pass, layer));
        }
    }

    private static void drawTranslucent(RenderPass pass, RenderPipeline pipeline) {
        if (DRAWS.isEmpty()) {
            return;
        }

        bind(pass, pipeline);
        for (Draw draw : DRAWS) {
            pass.setUniform("DynamicTransforms", draw.transform());
            draw.translucent().forEach(mesh -> mesh.draw(pass));
        }
    }

    private static void bind(RenderPass pass, RenderPipeline pipeline) {
        Minecraft minecraft = Minecraft.getInstance();
        pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
        pass.setUniform("Sampler0", minecraft.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getTextureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST, true));
        pass.setUniform("Sampler2", minecraft.gameRenderer.lightmap(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }

    private record Draw(List<MobileChunkSection> sections, List<TranslucentMesh> translucent, GpuBufferSlice transform) {
    }
}
