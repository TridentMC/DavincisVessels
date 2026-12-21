package com.tridevmc.davincisvessels.client.render;

import com.tridevmc.davincisvessels.DavincisVesselsMod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

import java.util.List;

public final class TileEntityHelmRenderer {
    private static final StandaloneModelKey<BlockStateModelPart> STAND = new StandaloneModelKey<>(() -> "helm_stand");
    private static final StandaloneModelKey<BlockStateModelPart> WHEEL = new StandaloneModelKey<>(() -> "helm_wheel");
    private static final int[] NO_TINTS = {};
    private static final float AXLE_HEIGHT = 10F / 16F;

    public static void register(ModelEvent.RegisterStandalone event) {
        event.register(STAND, SimpleUnbakedStandaloneModel.simpleModelWrapper(
                Identifier.fromNamespaceAndPath(DavincisVesselsMod.MOD_ID, "block/helm_stand")));
        event.register(WHEEL, SimpleUnbakedStandaloneModel.simpleModelWrapper(
                Identifier.fromNamespaceAndPath(DavincisVesselsMod.MOD_ID, "block/helm_wheel")));
    }

    static void submit(RenderVessel.State state, PoseStack poses, SubmitNodeCollector collector) {
        poses.translate(.5, 0, .5);
        poses.rotateDegrees(Axis.YP, 180 - state.pose.heading());
        poses.translate(-.5, 0, -.5);
        submitPart(STAND, state, poses, collector);
        poses.translate(.5, AXLE_HEIGHT, 0);
        poses.rotateDegrees(Axis.ZP, state.pose.wheel());
        poses.translate(-.5, -AXLE_HEIGHT, 0);
        submitPart(WHEEL, state, poses, collector);
    }

    private static void submitPart(StandaloneModelKey<BlockStateModelPart> key, RenderVessel.State state,
                                   PoseStack poses, SubmitNodeCollector collector) {
        var part = Minecraft.getInstance().getModelManager().getStandaloneModel(key);
        collector.submitBlockModel(poses, Sheets.cutoutBlockItemSheet(), List.of(part), NO_TINTS,
                state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
}
