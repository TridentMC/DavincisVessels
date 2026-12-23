package com.tridevmc.davincisvessels.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tridevmc.davincisvessels.common.entity.EntitySeat;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class RenderSeat extends EntityRenderer<EntitySeat, EntityRenderState> {
    public RenderSeat(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack matrix, SubmitNodeCollector collector, CameraRenderState camera) {
        //dont
    }

}
