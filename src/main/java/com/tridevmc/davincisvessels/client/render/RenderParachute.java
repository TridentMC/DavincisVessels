package com.tridevmc.davincisvessels.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tridevmc.davincisvessels.common.entity.EntityParachute;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

public class RenderParachute extends EntityRenderer<EntityParachute, RenderParachute.State> {
    public static final Identifier PARACHUTE_TEXTURE = Identifier.fromNamespaceAndPath("davincisvessels", "textures/entity/parachute.png");

    private final ModelParachute model;

    public RenderParachute(EntityRendererProvider.Context context) {
        super(context);
        this.model = new ModelParachute(context.bakeLayer(ModelParachute.LAYER));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EntityParachute parachute, State state, float partialTicks) {
        super.extractRenderState(parachute, state, partialTicks);
        Entity passenger = parachute.getFirstPassenger();
        state.height = passenger != null ? passenger.getBbHeight() * 2.5F : 4F;
    }

    @Override
    public void submit(State state, PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
        matrix.pushPose();
        matrix.translate(0F, state.height, 0F);

        matrix.pushPose();
        matrix.scale(1F, -1F, -1F);
        collector.submitModel(this.model, state, matrix, PARACHUTE_TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        matrix.popPose();

        collector.submitCustomGeometry(matrix, RenderTypes.lines(), (pose, buffer) -> {
            line(pose, buffer, -1F, 1F);
            line(pose, buffer, -1F, -1F);
            line(pose, buffer, 1F, 1F);
            line(pose, buffer, 1F, -1F);
        });
        matrix.popPose();
        super.submit(state, matrix, collector, camera);
    }

    private static void line(PoseStack.Pose pose, VertexConsumer buffer, float x, float z) {
        buffer.addVertex(pose, 0F, -3F, 0F).setColor(0xFF000000).setNormal(pose, x, 3F, z).setLineWidth(4F);
        buffer.addVertex(pose, x, 0F, z).setColor(0xFF000000).setNormal(pose, x, 3F, z).setLineWidth(4F);
    }

    public static class State extends EntityRenderState {
        public float height;
    }
}
